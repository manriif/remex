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
 * The instructions that delay and measure time.
 */
public sealed class TimeInstruction : Instruction()

/**
 * Pushes the handle of a mark of the monotonic time source, like TimeSource.Monotonic.markNow().
 */
public data object MarkTimeInstruction : TimeInstruction() {

    override val instructionId: InstructionId
        get() = TimeMark

    override fun toString(symbols: Symbols?): String =
        format("Mark the time")
}

/**
 * Pops a time mark handle and pushes the time elapsed since, as Duration.toComponents gives
 * it: the whole seconds as a Long, then the nanoseconds of the second as an Int.
 */
public data object ElapsedTimeInstruction : TimeInstruction() {

    override val instructionId: InstructionId
        get() = TimeElapsed

    override fun toString(symbols: Symbols?): String =
        format("Push the time elapsed since the mark")
}

/**
 * Pops a Long of milliseconds and suspends the current task for that long, like delay(Long).
 */
public data object DelayTimeInstruction : TimeInstruction() {

    override val instructionId: InstructionId
        get() = TimeDelay

    override fun toString(symbols: Symbols?): String =
        format("Delay by milliseconds")
}

/**
 * Pops the nanoseconds of the second, then the whole seconds of a duration, and suspends the
 * current task for that long, like delay(Duration).
 */
public data object DelayDurationTimeInstruction : TimeInstruction() {

    override val instructionId: InstructionId
        get() = TimeDelayDuration

    override fun toString(symbols: Symbols?): String =
        format("Delay by a duration")
}
