package shuttle.client.program

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.variables.ConstantVariable
import shuttle.client.compiler.variables.ExportedVariable
import shuttle.client.compiler.variables.InitializedVariable
import shuttle.client.compiler.variables.InvocationVariable
import shuttle.client.compiler.variables.Variable
import shuttle.client.compiler.variables.UninitializedVariable
import shuttle.client.compiler.variables.UnitVariable
import shuttle.client.compiler.variables.VariableBase
import shuttle.client.export.Export
import shuttle.client.export.ExportImpl
import shuttle.client.import.Import
import shuttle.client.import.ResolvableImport
import shuttle.client.import.ResolvedImport
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.client.program.ProgramBuilder.ResolvableVar
import shuttle.client.program.ProgramBuilder.ResolvedVar
import shuttle.client.program.ProgramBuilder.ValProp
import shuttle.client.program.ProgramBuilder.VarProp
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import kotlin.reflect.KProperty

internal class ProgramBuilderImpl<Api>(
    private val compilation: Compilation,
    override val api: Api
) : ProgramBuilder<Api>,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Constant global references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createConstantProperty(value: Value<T>): ValProp<T> = notClosed {
        ConstantVariable.Property(compilation, value)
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
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Import.Resolvable<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvableVar<T> = notClosed {
        when (this) {
            is ResolvableImport ->
        }
    }

    override fun <T> Import.Resolved<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<T> = notClosed {
        when (this) {
            is ResolvedImport<*, T> -> getOrCreateVariable(compilation, property.name)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <Input, Output> invoke(
        invocable: InvocableImpl<Input, *, *, Output>,
        input: ResolvableVar<Input>
    ): ResolvableVar<Output> = notClosed {
        val variable = when (input) {
            is InvocationVariable -> input
        }

        val export = compilation.named(invocable.name) {
            invocable.contribute(this, input)
        }

        // TODO markers, group exports
        TODO()
    }

    override fun <I, O> Invocable<I, O>.invoke(input: ResolvableVar<I>): ResolvableVar<O> =
        invoke(impl, input)

    override fun <O> Invocable<Unit, O>.invoke(): ResolvableVar<O> =
        invoke(impl, UnitVariable)

    override fun <I> Invocable<I, Unit>.invoke(input: ResolvableVar<I>) {
        val _ = invoke(impl, input)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(impl, UnitVariable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    //  Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Variable<T>.export(): Export<T> {
        /*val type = when (this) {
            is VariableBase.Exportable -> type
            is VariableGroup -> TODO()
        }

        val variable = compilation.createExportedVariable(name, type)

        if (variable is ExportedVariable) {
            compilation.currentBlock.addInstruction(
                VariableInstructionResolver.Push(variable)
            )
        }*/

        return ExportImpl(variable.marker)
    }
}