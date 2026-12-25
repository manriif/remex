/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.block.JumpBlockInterruption
import remex.client.dsl.BlockScope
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