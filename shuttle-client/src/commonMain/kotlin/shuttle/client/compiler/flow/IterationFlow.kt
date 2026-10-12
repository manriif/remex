package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.dsl.BlockScope
import shuttle.client.compiler.block.JumpBlockInterruption
import shuttle.client.dsl.flow.LoopControl
import shuttle.closeable.UnsafeCloseableScope

internal open class IterationFlow<R>(protected val block: Block<R>) : UnsafeCloseableScope() {

    val conditionMarker = block.marker("loop_condition")
    val bodyMarker = block.marker("loop_body")
    val endMarker = block.marker("loop_end")

    init {
        block.addOnCloseListener(::close)
    }

    fun applyBody(body: BlockScope<R>.(LoopControl) -> Unit) = notClosed {
        check(!bodyMarker.isPlaced) {
            "Loop body is already set"
        }

        bodyMarker.place()

        block.scoped {
            LoopControlImpl().use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyCondition(block: () -> Unit) = notClosed {
        check(!conditionMarker.isPlaced) {
            "Evaluation can only be set once"
        }

        conditionMarker.place()
        block()
    }

    override fun onClose() {
        check(bodyMarker.isPlaced) {
            "Loop body was not set"
        }

        endMarker.place()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private inner class LoopControlImpl : LoopControl, UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw JumpBlockInterruption(endMarker)
        }

        override fun Continue(): Nothing = notClosed {
            throw JumpBlockInterruption(conditionMarker)
        }
    }
}