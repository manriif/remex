package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.ExceptionInstructionResolver
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.RuntimeInstructionResolver
import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.ExportInterceptor

internal abstract class BlockException : Throwable() {

    abstract fun intercept(block: Block<*>)
}

internal class AbortBlockException(private val resultCode: StackValueSource) : BlockException() {

    override fun intercept(block: Block<*>) {
        resultCode.push(block)
        block.addInstruction(RuntimeInstructionResolver.Abort)
    }
}

internal class JumpBlockException(private val marker: BlockMarker) : BlockException() {

    override fun intercept(block: Block<*>) {
        block.addInstruction(JumpInstructionResolver.To(marker))
    }
}

internal class ThrowBlockException : BlockException() {

    override fun intercept(block: Block<*>) {
        block.addInstruction(ExceptionInstructionResolver.Throw)
    }
}

internal class ValueReturnException(
    private val returnMarker: BlockMarker,
    private val interceptor: ExportInterceptor<Any>
): BlockException() {

    @Suppress("UNCHECKED_CAST")
    override fun intercept(block: Block<*>) {
        interceptor.intercept(block as Block<Any>)
        block.addInstruction(JumpInstructionResolver.To(returnMarker))
    }
}