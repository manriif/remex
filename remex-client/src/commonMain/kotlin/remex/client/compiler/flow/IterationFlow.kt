package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.dsl.BlockScope
import remex.client.compiler.block.JumpBlockInterruption
import remex.client.dsl.flow.LoopControl
import remex.utils.closeable.UnsafeCloseableScope

internal class IterationFlow<R>(private val block: Block<R>) : UnsafeCloseableScope() {

    val conditionLabel = block.label("loop_condition")
    val bodyLabel = block.label("loop_body")
    val endLabel = block.label("loop_end")

    /**
     * Whether a Continue jumps to the condition.
     */
    var continued = false
        private set

    init {
        block.addOnCloseListener(::close)
    }

    fun applyBody(body: BlockScope<R>.(LoopControl) -> Unit) = notClosed {
        check(!bodyLabel.isPlaced) {
            "Loop body is already set"
        }

        bodyLabel.place()

        block.scoped {
            LoopControlImpl().use { loop ->
                body(this, loop)
            }
        }
    }

    fun applyCondition(block: () -> Unit) = notClosed {
        check(!conditionLabel.isPlaced) {
            "Loop condition can only be set once"
        }

        conditionLabel.place()
        block()
    }

    override fun onClose() {
        check(bodyLabel.isPlaced) {
            "Loop body was not set"
        }

        check(conditionLabel.isPlaced) {
            "Loop condition was not set"
        }

        endLabel.place()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Loop
    ///////////////////////////////////////////////////////////////////////////

    private inner class LoopControlImpl : LoopControl, UnsafeCloseableScope() {

        override fun Break(): Nothing = notClosed {
            throw JumpBlockInterruption(endLabel, block.frame)
        }

        override fun Continue(): Nothing = notClosed {
            continued = true
            throw JumpBlockInterruption(conditionLabel, block.frame)
        }
    }
}