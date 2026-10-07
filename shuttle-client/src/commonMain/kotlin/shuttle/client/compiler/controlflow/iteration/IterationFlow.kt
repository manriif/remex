package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.JumpToReturnException
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.JumpInstructionResolver
import shuttle.closeable.UnsafeCloseableScope

internal open class IterationFlow(protected val block: Block) : UnsafeCloseableScope() {

    protected val conditionsMarker = block.marker("loop_conditions")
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
            LoopImpl(conditionsMarker, endMarker).use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyConditions(evaluation: BooleanReference) = notClosed {
        check(!conditionsMarker.isMarked) {
            "Condition(s) can only be set once"
        }

        conditionsMarker.mark()
        evaluation.impl.push(block)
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