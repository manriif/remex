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

internal class JumpBlockInterruption(private val label: Label) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction(JumpPendingInstruction.To(label))
    }
}

internal class ThrowBlockInterruption : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction(ExceptionPendingInstruction.Throw)
    }
}

internal class ReturnBlockInterruption private constructor(
    private val label: Label,
    private val interception: Interception<*>,
): BlockInterruption() {

    override fun emit(block: Block<*>) {
        interception.intercept(block)
        block.addInstruction(JumpPendingInstruction.To(label))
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
            label: Label,
            interceptor: ReturnInterceptor<R>,
            value: R
        ) = ReturnBlockInterruption(
            label = label,
            interception = Interception(interceptor, value),
        )
    }
}