package shuttle.client.function

import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.InputReference
import shuttle.client.reference.ReadableVariable
import shuttle.client.reference.OutputReference
import shuttle.client.reference.Reference
import shuttle.client.reference.ReferenceResolvers
import shuttle.client.reference.Variable
import shuttle.closeable.UnsafeCloseableScope
import shuttle.client.reference.impl
import shuttle.instruction.Path
import shuttle.instruction.ValuePull
import shuttle.instruction.VariablePush
import shuttle.instruction.writeInstruction

internal class FunctionScopeImpl<Input, InputRef, OutputRef, Output>(
    private val resolvers: ReferenceResolvers<Input, InputRef, OutputRef, Output>,
    private val writer: BytecodeWriter,
    private val deepness: Short,
) : FunctionScope<Input, Output>,
    UnsafeCloseableScope() {

    private var nextVariableIndex: Int = 0

    private fun scoped(block: FunctionScopeImpl<Input, InputRef, OutputRef, Output>.() -> Unit) {
        check(deepness <= Short.MAX_VALUE) { "No more scopes can be opened" }
        FunctionScopeImpl(resolvers, writer, (deepness + 1).toShort()).use(block)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Variables
    ///////////////////////////////////////////////////////////////////////////

    private fun nextVariableIndex(): Short {
        check(nextVariableIndex <= Short.MAX_VALUE) { "No more variables can be declared" }
        return (nextVariableIndex++).toShort()
    }

    override fun <T> variable(input: Reference.Input<Input, T>): Variable<T> {
        val input = input.impl
        val path = Path(deepness, nextVariableIndex())
        val variable = ReadableVariable<T>(path)
        val identifier = resolvers.createResolver(input)

        writer.writeInstruction(VariablePush(input.dataType))
        writer.writeInstruction(ValuePull(identifier, path))

        return variable
    }

    override fun <T> variable(output: Reference.Output<Output, T>): Variable.Mutable<T> {
        TODO("Not yet implemented")
    }

    override fun <T> Variable.Mutable<T>.assign(value: Variable<T>) {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Procedures
    ///////////////////////////////////////////////////////////////////////////

    fun <I : Any, IR : Any, OR : Any, O : Any> callProcedure(
        identifier: Int,
        inputReferences: List<InputReference<I, *>>,
        outputReferences: List<OutputReference<O, *>>,
    ) {

    }

    override fun Function.Void.invoke() {
        TODO("Not yet implemented")
    }

    override fun <R : Any> Function.Output<*, R>.invoke(): Variable<R> {
        TODO("Not yet implemented")
    }

    override fun <I : Any, IR : Any, OR : Any, O : Any> Function<I, IR, OR, O>.invoke(
        input: Reference.Raw<Input, I>
    ): Variable<OR> {
        TODO("Not yet implemented")
    }

}