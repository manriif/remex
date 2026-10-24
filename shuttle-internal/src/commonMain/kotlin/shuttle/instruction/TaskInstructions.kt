package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class TaskInstruction : Instruction()

/**
 * Starts a task at the next instruction with a copy of the current frame.
 * The current task pushes the task handle and continues at the end index.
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

    internal object Codec : SelfInstructionCodec<EndTaskInstruction>(EndTaskInstruction)
}

/**
 * Pops the result and ends the current task.
 */
public data object ReturnTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskReturn

    override fun toString(symbols: Symbols?): String =
        format("End the task with its result")

    internal object Codec : SelfInstructionCodec<ReturnTaskInstruction>(ReturnTaskInstruction)
}

/**
 * Pops a task handle and suspends until the task ends. Never throws the task failure.
 */
public data object JoinTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskJoin

    override fun toString(symbols: Symbols?): String =
        format("Wait for the task")

    internal object Codec : SelfInstructionCodec<JoinTaskInstruction>(JoinTaskInstruction)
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

    internal object Codec : SelfInstructionCodec<AwaitTaskInstruction>(AwaitTaskInstruction)
}

/**
 * Pops a task handle and requests its cancellation without waiting.
 */
public data object CancelTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskCancel

    override fun toString(symbols: Symbols?): String =
        format("Cancel the task")

    internal object Codec : SelfInstructionCodec<CancelTaskInstruction>(CancelTaskInstruction)
}

/**
 * Pops a task handle and pushes whether the task is active.
 */
public data object IsActiveTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsActive

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is active")

    internal object Codec : SelfInstructionCodec<IsActiveTaskInstruction>(IsActiveTaskInstruction)
}

/**
 * Pops a task handle and pushes whether the task is completed.
 */
public data object IsCompletedTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCompleted

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is completed")

    internal object Codec :
        SelfInstructionCodec<IsCompletedTaskInstruction>(IsCompletedTaskInstruction)
}

/**
 * Pops a task handle and pushes whether the task is cancelled. A failed task counts as cancelled.
 */
public data object IsCancelledTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCancelled

    override fun toString(symbols: Symbols?): String =
        format("Check whether the task is cancelled")

    internal object Codec :
        SelfInstructionCodec<IsCancelledTaskInstruction>(IsCancelledTaskInstruction)
}
