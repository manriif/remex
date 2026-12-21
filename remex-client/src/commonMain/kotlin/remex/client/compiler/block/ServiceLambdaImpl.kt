package remex.client.compiler.block

import remex.adapter.Adapter
import remex.client.adapter.Shape
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.operand.LocalsSource
import remex.client.compiler.reference.widenedTo
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.ServiceLambda
import remex.client.dsl.ServiceLambdaScope
import remex.internal.instruction.CreateLambdaInstruction
import remex.internal.instruction.EndTaskInstruction

internal class ServiceLambdaImpl(
    private val suspend: Boolean,
    private val lambda: Function<*>,
    private val body: ServiceLambdaScope.() -> Unit
) : ServiceLambda {

    /**
     * The lambda the program defined, or a new one created here.
     */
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
        else -> error("${this::class.simpleName} is not a lambda of the Remex client")
    }

// The body of a lambda. Its values are read like the results of a call, its result pushed like
// the arguments of one.
private class LambdaBody(private val task: Block<Nothing>) : ServiceLambdaScope {

    private val values = mutableListOf<LocalVariable<*>>()

    override fun <A> value(adapter: Adapter<*, A>): A =
        ReferenceBuilder(LocalsSource(task.variables, values)).build(adapter)

    override fun <R> returning(
        result: Adapter<*, R>?,
        shape: Shape?,
        body: BlockScope<Nothing>.() -> R
    ) {
        values.asReversed().forEach { it.store(task) }

        val given = task.scoped(body).getOrNull() ?: return
        val descriptor = result ?: return
        val value = if (shape == null) given else given.widenedTo(shape)

        leavesOf(value, descriptor).asReversed().forEach { leaf ->
            leaf.operand.emit(task)
        }
    }
}
