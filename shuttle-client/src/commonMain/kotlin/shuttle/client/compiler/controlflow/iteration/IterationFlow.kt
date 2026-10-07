package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.JumpToReturnException
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.closeable.UnsafeCloseableScope

internal open class IterationFlow(protected val block: Block) : UnsafeCloseableScope() {

    protected val evaluationMarker = block.marker("loop_evaluation")
    protected val bodyMarker = block.marker("loop_body")
    private val endMarker = block.marker("loop_end")

    init {
        block.addOnCloseListener(::close)
    }

    fun applyBody(body: BlockScope.(Loop) -> Unit) = notClosed {
        check(!bodyMarker.isMarked) {
            "Loop body is already set"
        }

        bodyMarker.mark()

        block.scoped {
            LoopImpl(evaluationMarker, endMarker).use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyEvaluation(evaluation: BooleanReference) = notClosed {
        check(!evaluationMarker.isMarked) {
            "Condition(s) can only be set once"
        }

        evaluationMarker.mark()
        evaluation.impl.source.push(block)
        block.addInstruction(JumpInstructionResolver.IfTrue(bodyMarker))
    }

    override fun onClose() {
        endMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private class LoopImpl(
        private val conditionsMarker: BlockMarker,
        private val endMarker: BlockMarker
    ) : Loop,
        UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw JumpToReturnException(endMarker)
        }

        override fun Continue(): Nothing = notClosed {
            throw JumpToReturnException(conditionsMarker)
        }
    }
}