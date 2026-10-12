package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.ExceptionInstructionResolver
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.RuntimeInstructionResolver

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

internal class ValueReturnException private constructor(
    private val marker: BlockMarker,
    private val interception: Interception<*>,
): BlockException() {

    override fun intercept(block: Block<*>) {
        interception.intercept(block)
        block.addInstruction(JumpInstructionResolver.To(marker))
    }

    private class Interception<R>(
        private val interceptor: ReturnInterceptor<R>,
        private val value: R
    ) {

        @Suppress("UNCHECKED_CAST")
        fun intercept(block: Block<*>) = interceptor.intercept(block as Block<R>, value)
    }

    companion object {

        operator fun <R> invoke(
            marker: BlockMarker,
            interceptor: ReturnInterceptor<R>,
            value: R
        ) = ValueReturnException(
            marker = marker,
            interception = Interception(interceptor, value),
        )
    }
}