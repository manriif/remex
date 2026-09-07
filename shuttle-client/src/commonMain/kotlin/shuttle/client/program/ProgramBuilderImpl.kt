package shuttle.client.program

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.exception.Caught
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.Reference.Readable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitReference
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.exports.OutputExporter
import shuttle.client.imports.Import
import shuttle.client.imports.BoundImport
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.client.program.ProgramBuilder.ValProp
import shuttle.client.program.ProgramBuilder.VarProp
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import kotlin.reflect.KProperty

internal class ProgramBuilderImpl<Api>(
    private val compilation: Compilation,
    override val api: Api,
    private val exporter: Exporter
) : ProgramBuilder<Api>,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Import / Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Import<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Readable<T> = notClosed {
        when (this) {
            is BoundImport<T> -> getOrCreateVariable(compilation, property.name)
        }
    }

    override fun <T> Exportable<T>.export(): Export<T> {
        val block = compilation.currentBlock

        return when (this) {
            is ReadableVariable -> {
                block.addInstruction(VariableInstructionResolver.Load(this))
                exporter.export(compilation, name, type)
            }

            is OutputArgument<*, T> -> CompositeExport(
                export = export,
                mapper = exportMapper,
                exports = variables.map { (name, value) ->
                    block.addInstruction(VariableInstructionResolver.Load(value))
                    exporter.export(compilation, name, value.type)
                }
            )
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <Input, Exp, Output> invoke(
        invocable: InvocableImpl<Input, *, Exp, Output>,
        input: Argument<Input>
    ): Reference.Output<Output> = notClosed {
        val importResolver = when (input) {
            is ArgumentReference -> input.createResolver()
        }

        val variables = mutableMapOf<String, UninitializedVariable<*>>()
        val exportResolver = OutputExporter(variables)

        val export = compilation.nested(invocable.name) {
            invocable.contribute(this, importResolver, exportResolver)
        }

        OutputArgument(
            export = export,
            exportMapper = invocable.exportMapper,
            variables = variables.toMap(),
        )
    }

    override fun <I, O> Invocable<I, O>.invoke(input: Argument<I>): Output<O> =
        invoke(impl, input)

    override fun <O> Invocable<Unit, O>.invoke(): Output<O> =
        invoke(impl, UnitReference)

    override fun <I> Invocable<I, Unit>.invoke(input: Argument<I>) {
        val _ = invoke(impl, input)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(impl, UnitReference)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Constant global references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createConstantProperty(value: Value<T>): ValProp<T> = notClosed {
        ConstantVariable.Property(compilation.variables, value)
    }

    override fun Val(value: Boolean): ValProp<Boolean> =
        createConstantProperty(Value.OfBoolean(value))

    override fun Val(value: Byte): ValProp<Byte> =
        createConstantProperty(Value.OfByte(value))

    override fun Val(value: Short): ValProp<Short> =
        createConstantProperty(Value.OfShort(value))

    override fun Val(value: Int): ValProp<Int> =
        createConstantProperty(Value.OfInt(value))

    override fun Val(value: Long): ValProp<Long> =
        createConstantProperty(Value.OfLong(value))

    override fun Val(value: Float): ValProp<Float> =
        createConstantProperty(Value.OfFloat(value))

    override fun Val(value: Double): ValProp<Double> =
        createConstantProperty(Value.OfDouble(value))

    override fun Val(value: Char): ValProp<Char> =
        createConstantProperty(Value.OfChar(value))

    override fun Val(value: String): ValProp<String> =
        createConstantProperty(Value.OfString(value))

    override fun Val(value: String?): ValProp<String?> =
        createConstantProperty(Value.OfNullableString(value))

    override fun Val(value: ByteArray): ValProp<ByteArray> =
        createConstantProperty(Value.OfByteArray(value))

    ///////////////////////////////////////////////////////////////////////////
    // Initialized local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createInitializedProperty(initialValue: Value<T>): VarProp<T> = notClosed {
        InitializedVariable.Property(compilation, initialValue)
    }

    override fun Var(initialValue: Boolean): VarProp<Boolean> =
        createInitializedProperty(Value.OfBoolean(initialValue))

    override fun Var(initialValue: Byte): VarProp<Byte> =
        createInitializedProperty(Value.OfByte(initialValue))

    override fun Var(initialValue: Short): VarProp<Short> =
        createInitializedProperty(Value.OfShort(initialValue))

    override fun Var(initialValue: Int): VarProp<Int> =
        createInitializedProperty(Value.OfInt(initialValue))

    override fun Var(initialValue: Long): VarProp<Long> =
        createInitializedProperty(Value.OfLong(initialValue))

    override fun Var(initialValue: Float): VarProp<Float> =
        createInitializedProperty(Value.OfFloat(initialValue))

    override fun Var(initialValue: Double): VarProp<Double> =
        createInitializedProperty(Value.OfDouble(initialValue))

    override fun Var(initialValue: Char): VarProp<Char> =
        createInitializedProperty(Value.OfChar(initialValue))

    override fun Var(initialValue: String): VarProp<String> =
        createInitializedProperty(Value.OfString(initialValue))

    override fun Var(initialValue: String?): VarProp<String?> =
        createInitializedProperty(Value.OfNullableString(initialValue))

    override fun Var(initialValue: ByteArray): VarProp<ByteArray> =
        createInitializedProperty(Value.OfByteArray(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    override fun Try(block: () -> Unit): Try {
        TODO("Not yet implemented")
    }

    override fun Throw(caught: Caught): Nothing {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun Return(): Nothing {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////
}