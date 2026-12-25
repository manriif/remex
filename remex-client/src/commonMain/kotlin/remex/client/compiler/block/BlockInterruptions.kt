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
package remex.client.compiler.block

import remex.client.compiler.Label
import remex.client.compiler.SourceFrame
import remex.internal.instruction.AbortRuntimeInstruction
import remex.internal.instruction.NoWhenBranchRuntimeInstruction
import remex.internal.instruction.ThrowExceptionInstruction

/**
 * The frame is where the program left, which its instructions are written in.
 */
internal abstract class BlockInterruption(val frame: SourceFrame?) : Throwable() {

    abstract fun emit(block: Block<*>)
}

internal class AbortBlockInterruption(
    private val exitCode: Operand,
    frame: SourceFrame?
) : BlockInterruption(frame) {

    override fun emit(block: Block<*>) {
        exitCode.emit(block)
        block.addInstruction(AbortRuntimeInstruction)
    }
}

internal class JumpBlockInterruption(
    private val label: Label,
    frame: SourceFrame?
) : BlockInterruption(frame) {

    override fun emit(block: Block<*>) {
        check(label.task === block.task) {
            "Break and Continue cannot target a loop outside the current Launch or Async body"
        }

        block.jump(label)
    }
}

/**
 * Ends a block the program never goes on from, like after the Await of a task that never gives a
 * value, which always fails. Like code after a Kotlin call returning Nothing, nothing follows.
 */
internal class UnreachableBlockInterruption(frame: SourceFrame?) : BlockInterruption(frame) {

    override fun emit(block: Block<*>) = Unit
}

/**
 * Fails a When that covers every value of its subject when one still matches no branch, like
 * Kotlin's when.
 */
internal class NoWhenBranchBlockInterruption(frame: SourceFrame?) : BlockInterruption(frame) {

    override fun emit(block: Block<*>) = block.addInstruction(NoWhenBranchRuntimeInstruction)
}

internal class ThrowBlockInterruption(
    private val throwable: Operand,
    frame: SourceFrame?
) : BlockInterruption(frame) {

    override fun emit(block: Block<*>) {
        throwable.emit(block)
        block.addInstruction(ThrowExceptionInstruction)
    }
}

internal class ReturnBlockInterruption private constructor(
    private val label: Label,
    private val interception: Interception<*>,
    frame: SourceFrame?
) : BlockInterruption(frame) {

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

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        operator fun <R> invoke(
            label: Label,
            interceptor: ReturnInterceptor<R>,
            value: R,
            frame: SourceFrame?
        ) = ReturnBlockInterruption(
            label = label,
            interception = Interception(interceptor, value),
            frame = frame
        )
    }
}