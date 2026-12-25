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

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions that launch and await tasks.
 */
public sealed class TaskInstruction : Instruction()

/**
 * Starts a task at the next instruction with a copy of the current frame.
 * The current task pushes the task handle and continues at the end index.
 *
 * @property endIndex the instruction index after the task
 * @property supervised whether a failure of the task only ends it
 */
public class LaunchTaskInstruction(
    public val endIndex: Short,
    public val supervised: Boolean
) : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskLaunch

    override fun toString(symbols: Symbols?): String {
        val task = if (supervised) "supervised task" else "task"
        val end = symbols.labelName(endIndex)

        return format("Launch a $task, then continue at $end", endIndex, "supervised=$supervised")
    }

    internal companion object Codec : InstructionCodec<LaunchTaskInstruction> {

        override fun BufferWriter.write(value: LaunchTaskInstruction) {
            writeShort(value.endIndex)
            writeByte(if (value.supervised) 1 else 0)
        }

        override fun BufferReader.read(): LaunchTaskInstruction = LaunchTaskInstruction(
            endIndex = readShort(),
            supervised = readByte() != 0.toByte()
        )
    }
}

/**
 * Ends the current task without a result.
 */
public data object EndTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskEnd

    override fun toString(symbols: Symbols?): String =
        format("End the task")
}

/**
 * Pops the result and ends the current task.
 */
public data object ReturnTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskReturn

    override fun toString(symbols: Symbols?): String =
        format("End the task with its result")
}

/**
 * Pops the values of the result, the first one on top, and ends the current task with them. A
 * value of several leaves leaves its task this way, without a collection to hold it.
 *
 * @property count how many values the result has
 */
public class ReturnValuesTaskInstruction(public val count: Short) : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskReturnValues

    override fun toString(symbols: Symbols?): String =
        format("End the task with the $count values of its result", count)

    internal companion object Codec : ShortOperandCodec<ReturnValuesTaskInstruction>(
        operand = ReturnValuesTaskInstruction::count,
        instantiate = ::ReturnValuesTaskInstruction
    )
}

/**
 * Pops a task handle and suspends until the task ends. Never throws the task failure.
 */
public data object JoinTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskJoin

    override fun toString(symbols: Symbols?): String =
        format("Wait for the task")
}

/**
 * Pops a task handle, suspends until the task ends and pushes its result.
 * Throws the task failure if it failed.
 */
public data object AwaitTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskAwait

    override fun toString(symbols: Symbols?): String =
        format("Wait for the task result")
}

/**
 * Pops a task handle, suspends until the task ends and pushes the values of its result, the first
 * one on top, as ReturnValuesTaskInstruction popped them. Throws the task failure if it failed.
 *
 * @property count how many values the result has
 */
public class AwaitValuesTaskInstruction(public val count: Short) : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskAwaitValues

    override fun toString(symbols: Symbols?): String =
        format("Wait for the $count values of the task result", count)

    internal companion object Codec : ShortOperandCodec<AwaitValuesTaskInstruction>(
        operand = AwaitValuesTaskInstruction::count,
        instantiate = ::AwaitValuesTaskInstruction
    )
}

/**
 * Pops the nanoseconds of the second and the whole seconds of a duration, then a task handle.
 * Suspends until the task ends and pushes its result, like AwaitTaskInstruction. When the
 * duration runs out first, cancels the task, waits for it to end and pushes null.
 */
public data object AwaitTimeoutTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskAwaitTimeout

    override fun toString(symbols: Symbols?): String =
        format("Wait for the task result until the duration runs out")
}

/**
 * Pops a task handle and requests its cancellation without waiting.
 */
public data object CancelTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskCancel

    override fun toString(symbols: Symbols?): String =
        format("Cancel the task")
}

/**
 * Pops a task handle and pushes whether the task is active.
 */
public data object IsActiveTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsActive

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is active")
}

/**
 * Pops a task handle and pushes whether the task is completed.
 */
public data object IsCompletedTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCompleted

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is completed")
}

/**
 * Pops a task handle and pushes whether the task is cancelled. A failed task counts as cancelled.
 */
public data object IsCancelledTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCancelled

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is cancelled")
}
