package shuttle.client.compiler.block

import shuttle.client.compiler.instructions.JumpInstructionResolver

internal abstract class ReturnException : Throwable() {

    abstract fun intercept(block: Block)
}

internal class JumpToReturnException(private val marker: BlockMarker) : ReturnException() {

    override fun intercept(block: Block) {
        block.addInstruction(JumpInstructionResolver.To(marker))
    }
}