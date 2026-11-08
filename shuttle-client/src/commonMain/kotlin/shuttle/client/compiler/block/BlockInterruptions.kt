package shuttle.client.compiler.block

import shuttle.client.compiler.Label
import shuttle.instruction.AbortRuntimeInstruction
import shuttle.instruction.ThrowExceptionInstruction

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
        check(label.task === block.task) {
            "Break and Continue cannot target a loop outside the current Launch or Async body"
        }

        block.jump(label)
    }
}

internal class ThrowBlockInterruption(private val throwable: Operand) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        throwable.emit(block)
        block.addInstruction(ThrowExceptionInstruction)
    }
}

internal class ReturnBlockInterruption private constructor(
    private val label: Label,
    private val interception: Interception<*>,
) : BlockInterruption() {

    override fun emit(block: Block<*>) {
        check(label.task === block.task) {
            "Return cannot target another task"
        }

        interception.intercept(block)
        block.jump(label)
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