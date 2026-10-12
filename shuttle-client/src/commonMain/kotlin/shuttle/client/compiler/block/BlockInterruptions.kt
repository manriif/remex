package shuttle.client.compiler.block

import shuttle.client.compiler.instruction.ExceptionPendingInstruction
import shuttle.client.compiler.instruction.JumpPendingInstruction
import shuttle.client.compiler.instruction.RuntimePendingInstruction

internal abstract class BlockInterruption : Throwable() {

    abstract fun emit(block: Block<*>)
}

internal class AbortBlockInterruption(private val exitCode: Operand) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        exitCode.emit(block)
        block.addInstruction(RuntimePendingInstruction.Abort)
    }
}

internal class JumpBlockInterruption(private val marker: Label) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction(JumpPendingInstruction.To(marker))
    }
}

internal class ThrowBlockInterruption : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction(ExceptionPendingInstruction.Throw)
    }
}

internal class ReturnBlockInterruption private constructor(
    private val marker: Label,
    private val interception: Interception<*>,
): BlockInterruption() {

    override fun emit(block: Block<*>) {
        interception.intercept(block)
        block.addInstruction(JumpPendingInstruction.To(marker))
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
            marker: Label,
            interceptor: ReturnInterceptor<R>,
            value: R
        ) = ReturnBlockInterruption(
            marker = marker,
            interception = Interception(interceptor, value),
        )
    }
}