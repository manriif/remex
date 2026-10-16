package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class TaskInstruction : Instruction()

// Starts a task at the next instruction with a copy of the current frame.
// The current task pushes the task handle and continues at the end index.
public class LaunchTaskInstruction(
    public val endIndex: Short,
    public val supervised: Boolean
) : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskLaunch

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

// Ends the current task without a result.
public data object EndTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskEnd

    internal object Codec : SelfInstructionCodec<EndTaskInstruction>(EndTaskInstruction)
}

// Pops the result and ends the current task.
public data object ReturnTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskReturn

    internal object Codec : SelfInstructionCodec<ReturnTaskInstruction>(ReturnTaskInstruction)
}

// Pops a task handle and suspends until the task ends. Never throws the task failure.
public data object JoinTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskJoin

    internal object Codec : SelfInstructionCodec<JoinTaskInstruction>(JoinTaskInstruction)
}

// Pops a task handle, suspends until the task ends and pushes its result.
// Throws the task failure if it failed.
public data object AwaitTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskAwait

    internal object Codec : SelfInstructionCodec<AwaitTaskInstruction>(AwaitTaskInstruction)
}

public data object CancelTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskCancel

    internal object Codec : SelfInstructionCodec<CancelTaskInstruction>(CancelTaskInstruction)
}

public data object IsActiveTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsActive

    internal object Codec : SelfInstructionCodec<IsActiveTaskInstruction>(IsActiveTaskInstruction)
}

public data object IsCompletedTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCompleted

    internal object Codec : SelfInstructionCodec<IsCompletedTaskInstruction>(IsCompletedTaskInstruction)
}

public data object IsCancelledTaskInstruction : TaskInstruction() {

    override val instructionId: InstructionId
        get() = TaskIsCancelled

    internal object Codec : SelfInstructionCodec<IsCancelledTaskInstruction>(IsCancelledTaskInstruction)
}
