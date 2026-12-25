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

import remex.internal.instruction.AwaitTaskInstruction
import remex.internal.instruction.AwaitTimeoutTaskInstruction
import remex.internal.instruction.AwaitValuesTaskInstruction
import remex.internal.instruction.CloseResourceInstruction
import remex.internal.instruction.CloseStreamInstruction
import remex.internal.instruction.DelayDurationTimeInstruction
import remex.internal.instruction.DelayTimeInstruction
import remex.internal.instruction.EmitStreamInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.JoinTaskInstruction
import remex.internal.instruction.LockMutexInstruction
import remex.internal.instruction.NextStreamInstruction
import remex.internal.instruction.OpenStreamInstruction
import remex.internal.instruction.ToListInstruction

/**
 * A task that may not suspend is the body of a lambda that is not suspend, which its caller runs
 * without suspending. The tasks it launches may.
 */
internal class Task(private val name: String, val suspending: Boolean = true) {

    /**
     * Whether the task holds a suspending instruction.
     */
    var suspends: Boolean = false
        private set

    // Like Kotlin, a suspend call needs a context that may suspend.
    fun checkSuspending(message: () -> String) {
        check(suspending, message)
        suspends = true
    }

    override fun toString(): String = name
}

/**
 * The instructions the server runs suspending: waits, locks, delays and streams.
 */
internal val Instruction.suspends: Boolean
    get() = when (this) {
        JoinTaskInstruction,
        AwaitTaskInstruction,
        AwaitTimeoutTaskInstruction,
        is AwaitValuesTaskInstruction,
        LockMutexInstruction,
        DelayTimeInstruction,
        DelayDurationTimeInstruction,
        OpenStreamInstruction,
        CloseStreamInstruction,
        ToListInstruction,
        CloseResourceInstruction,
        is NextStreamInstruction,
        is EmitStreamInstruction -> true
        else -> false
    }
