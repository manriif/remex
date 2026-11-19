package shuttle.client.compiler.block

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.DescriptorScopeImpl
import shuttle.client.adapter.ExporterImpl
import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.ServiceLambda
import shuttle.client.dsl.ServiceLambdaScope
import shuttle.client.field.ExportField
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.internal.instruction.CreateLambdaInstruction
import shuttle.internal.instruction.EndTaskInstruction
import shuttle.reference.Reference

internal class ServiceLambdaImpl(
    private val suspend: Boolean,
    private val lambda: Function<*>,
    private val body: ServiceLambdaScope.() -> Unit
) : ServiceLambda {

    // The lambda the program defined, or a new one created here.
    fun emit(block: Block<*>) {
        when (val definition = block.definition(lambda)) {
            null -> create(block)
            else -> definition.emit(block, suspend, ::create)
        }
    }

    // CreateLambda, then the body as a task the server runs at each call.
    @IgnorableReturnValue
    private fun create(block: Block<*>): Task {
        val end = block.label("lambda_end")
        block.addInstruction { CreateLambdaInstruction(end.index) }

        val task = block.task("lambda", suspending = suspend)
        LambdaBody(task).body()
        task.addInstruction(EndTaskInstruction)

        end.place()
        return task.task
    }
}

internal val ServiceLambda.impl: ServiceLambdaImpl
    get() = when (this) {
        is ServiceLambdaImpl -> this
        else -> error("${this::class.simpleName} is not a lambda of the Shuttle client")
    }

// The body of a lambda. Its values are read like the results of a call, its result pushed like
// the arguments of one.
internal class LambdaBody(private val task: Block<Nothing>) : ServiceLambdaScope {

    private val values = mutableListOf<ExportField<*>>()

    override fun <A> value(adapter: ExportAdapter<A, *>): A {
        val fields = mutableListOf<ExportField<A>>()

        val value = ExporterImpl(
            getter = FieldGetter.self(),
            fields = ExportFields.locals(task.variables, fields)
        ).use { scope ->
            adapter.run { scope.describe() }
        }

        values += fields
        return value
    }

    override fun <R> returning(result: Descriptor<R>?, body: BlockScope<Nothing>.() -> R) {
        values.asReversed().forEach { it.variable.store(task) }

        val value = task.scoped(body).getOrNull() ?: return
        val descriptor = result ?: return
        val getters = mutableListOf<FieldGetter<R, Reference?>>()

        DescriptorScopeImpl(FieldGetter.self<R>(), getters).use { scope ->
            descriptor.run { scope.describe() }
        }

        getters.asReversed().forEach { getter -> getter.get(value).emitLeaf(task) }
    }
}
