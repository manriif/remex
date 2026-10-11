package shuttle.client.compiler.controlflow.iteration

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.JumpBlockException
import shuttle.closeable.UnsafeCloseableScope

internal open class IterationFlow<R>(protected val block: Block<R>) : UnsafeCloseableScope() {

    val evaluationMarker = block.marker("loop_evaluation")
    val bodyMarker = block.marker("loop_body")
    val endMarker = block.marker("loop_end")

    init {
        block.addOnCloseListener(::close)
    }

    fun applyBody(body: BlockScope<R>.(Loop) -> Unit) = notClosed {
        check(!bodyMarker.isMarked) {
            "Loop body is already set"
        }

        bodyMarker.mark()

        block.scoped {
            LoopImpl().use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyEvaluation(block: () -> Unit) = notClosed {
        check(!evaluationMarker.isMarked) {
            "Evaluation can only be set once"
        }

        evaluationMarker.mark()
        block()
    }

    override fun onClose() {
        check(bodyMarker.isMarked) {
            "Loop body was not set"
        }

        endMarker.mark()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private inner class LoopImpl : Loop, UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw JumpBlockException(endMarker)
        }

        override fun Continue(): Nothing = notClosed {
            throw JumpBlockException(evaluationMarker)
        }
    }
}