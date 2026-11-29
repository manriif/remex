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
