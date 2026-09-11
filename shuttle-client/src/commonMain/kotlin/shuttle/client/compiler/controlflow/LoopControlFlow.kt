package shuttle.client.compiler.controlflow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.JumpToReturnException
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationBase.Companion.impl
import shuttle.client.compiler.instructions.JumpInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal open class LoopControlFlow(protected val block: Block) : UnsafeCloseableScope() {

    protected val conditionsMarker = block.marker("loop_conditions")
    protected val bodyMarker = block.marker("loop_body")
    private val exitMarker = block.marker("loop_exit")

    init {
        block.addOnCloseListener(::close)
    }

    fun applyBody(body: BlockScope.(Loop) -> Unit) = notClosed {
        check(!bodyMarker.isMarked) {
            "Loop body is already set"
        }

        bodyMarker.mark()

        block.scoped {
            LoopImpl(conditionsMarker, exitMarker).use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyConditions(evaluation: Evaluation) = notClosed {
        check(!conditionsMarker.isMarked) {
            "Condition(s) can only be set once"
        }

        conditionsMarker.mark()
        evaluation.impl.addLoadInstruction(block)
        block.addInstruction(JumpInstructionResolver.IfTrue(bodyMarker))
    }

    override fun onClose() {
        exitMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private class LoopImpl(
        private val conditionsMarker: BlockMarker,
        private val exitMarker: BlockMarker
    ) : Loop,
        UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw JumpToReturnException(exitMarker)
        }

        override fun Continue(): Nothing = notClosed {
            throw JumpToReturnException(conditionsMarker)
        }
    }
}