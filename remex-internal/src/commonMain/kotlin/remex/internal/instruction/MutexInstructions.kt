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
package remex.internal.instruction

import remex.internal.bytecode.Symbols

/**
 * The instructions that create, lock and unlock mutexes.
 */
public sealed class MutexInstruction : Instruction()

/**
 * Pushes the handle of a new unlocked mutex.
 */
public data object CreateMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexCreate

    override fun toString(symbols: Symbols?): String =
        format("Create a mutex")
}

/**
 * Pops a mutex handle and suspends until the current task holds it.
 * The mutex is not reentrant, like a Kotlin Mutex.
 */
public data object LockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexLock

    override fun toString(symbols: Symbols?): String =
        format("Lock the mutex")
}

/**
 * Pops a mutex handle and releases it. Throws when the current task does not hold it.
 */
public data object UnlockMutexInstruction : MutexInstruction() {

    override val instructionId: InstructionId
        get() = MutexUnlock

    override fun toString(symbols: Symbols?): String =
        format("Unlock the mutex")
}
