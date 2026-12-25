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
 * The instructions that act on the run of the program, like returning or echoing.
 */
public sealed class RuntimeInstruction : Instruction()

/**
 * Pops an Int exit code and aborts the program.
 */
public data object AbortRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Abort

    override fun toString(symbols: Symbols?): String =
        format("Abort the program")
}

/**
 * Throws when the top value is null. The value stays on the stack.
 */
public data object RequireNotNullRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = RequireNotNull

    override fun toString(symbols: Symbols?): String =
        format("Require a non-null value")
}

/**
 * Pops a String message, then a Boolean. Throws IllegalArgumentException with the message when the
 * Boolean is false, like Kotlin's require.
 */
public data object RequireRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Require

    override fun toString(symbols: Symbols?): String =
        format("Require the value, or throw IllegalArgumentException with the message")
}

/**
 * Pops a String and emits it to the echoes of the invocation, in program order.
 */
public data object EchoRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = Echo

    override fun toString(symbols: Symbols?): String =
        format("Echo the message")
}

/**
 * Throws NoWhenBranchMatchedException, like a Kotlin when that covers every case when its subject
 * matches none of them.
 */
public data object NoWhenBranchRuntimeInstruction : RuntimeInstruction() {

    override val instructionId: InstructionId
        get() = NoWhenBranch

    override fun toString(symbols: Symbols?): String =
        format("Throw NoWhenBranchMatchedException")
}
