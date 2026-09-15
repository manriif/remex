package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockDsl
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.ExceptionInstructionResolver
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.instruction.StackInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal class IfControlFlow(
    private val block: Block,
    evaluation: Evaluation,
    body: BlockScope.() -> Unit
) : If,
    UnsafeCloseableScope() {

    private val falsePathMarker = block.marker("if_false_path")
    private val exitMarker = block.marker("if_exit")
    private val elifs = mutableMapOf<BlockMarker, Evaluation>()

    init {
        block.run {
            addOnCloseListener(::close)
        }
    }

    private fun addCheck(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> Unit)
    ) = block.run {
        evaluation.impl.push(this)
        addInstruction(JumpInstructionResolver.IfFalse(falsePathMarker))
        scoped(body)
        addInstruction(JumpInstructionResolver.To(exitMarker))
    }

    override fun Elif(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> Unit)
    ): If = notClosed {
        check(!falsePathMarker.isMarked) {
            "Elif block cannot be set after finally block"
        }

        block.run {
            evaluation.impl.push(this)
            addInstruction(JumpInstructionResolver.IfFalse(falsePathMarker))
        }

        this
    }

    override fun Else(body: @BlockDsl (BlockScope.() -> Unit))  = notClosed {
        check(!exitMarker.isMarked) {
            "Only one else block is allowed per if"
        }

        exitMarker.mark()
        block.scoped(body)
    }

    override fun onClose(): Unit = block.run {
        if (!exitMarker.isMarked) {
            exitMarker.mark()
        }

        // Check each catchable and jump to the first one that match
        catches.forEach { (marker, catchable) ->
            addInstruction(ExceptionInstructionResolver.Check(catchable))
            addInstruction(JumpInstructionResolver.IfTrue(marker))
        }

        // Will only get executed if no catch handler has matched in which case no jumping to
        // cleaner is performed
        addInstruction(ExceptionInstructionResolver.Throw)

        // Drop the exception result from the stack
        cleanMarker.mark()
        addInstruction(StackInstructionResolver.Drop)
    }
}