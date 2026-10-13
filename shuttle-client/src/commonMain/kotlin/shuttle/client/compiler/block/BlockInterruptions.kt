package shuttle.client.compiler.block

import shuttle.instruction.AbortRuntimeInstruction
import shuttle.instruction.ThrowExceptionInstruction
import shuttle.instruction.ToJumpInstruction

internal abstract class BlockInterruption : Throwable() {

    abstract fun emit(block: Block<*>)
}

internal class AbortBlockInterruption(private val exitCode: Operand) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        exitCode.emit(block)
        block.addInstruction(AbortRuntimeInstruction)
    }
}

internal class JumpBlockInterruption(private val label: Label) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction { ToJumpInstruction(label.index) }
    }
}

internal class ThrowBlockInterruption : BlockInterruption() {

    override fun emit(block: Block<*>) {
        block.addInstruction(ThrowExceptionInstruction)
    }
}

internal class ReturnBlockInterruption private constructor(
    private val label: Label,
    private val interception: Interception<*>,
) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        interception.intercept(block)
        block.addInstruction { ToJumpInstruction(label.index) }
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