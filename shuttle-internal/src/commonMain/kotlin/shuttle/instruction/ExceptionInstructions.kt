package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class ExceptionInstruction : Instruction()

public sealed class HandleExceptionInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch
///////////////////////////////////////////////////////////////////////////

// Pushes a handler on the current task. An exception thrown before the matching CatchLeave
// truncates the operand stack to its depth at CatchEnter, pushes the throwable and jumps to the
// handler.
public class CatchEnterExceptionInstruction(public val handlerInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionCatchEnter

    internal companion object Codec : InstructionCodec<CatchEnterExceptionInstruction> {

        override fun BufferWriter.write(value: CatchEnterExceptionInstruction) {
            writeShort(value.handlerInstructionIndex)
        }

        override fun BufferReader.read() = CatchEnterExceptionInstruction(
            handlerInstructionIndex = readShort()
        )
    }
}

// Pops the innermost handler of the current task.
public object CatchLeaveExceptionInstruction : ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatchLeave

    internal object Codec :
        SelfInstructionCodec<CatchLeaveExceptionInstruction>(CatchLeaveExceptionInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Create
///////////////////////////////////////////////////////////////////////////

// Pops the data leaves of a fault, the first one on top like call arguments, and pushes a new
// throwable handle.
public class CreateExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short
) : ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCreate

    internal companion object Codec : InstructionCodec<CreateExceptionInstruction> {

        override fun BufferWriter.write(value: CreateExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
        }

        override fun BufferReader.read() = CreateExceptionInstruction(
            namespace = readShort(),
            identifier = readShort()
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Check / Throw
///////////////////////////////////////////////////////////////////////////

// Pops a throwable handle and pushes whether it is the given fault.
public class CheckExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short
) : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheck

    internal companion object Codec : InstructionCodec<CheckExceptionInstruction> {

        override fun BufferWriter.write(value: CheckExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
        }

        override fun BufferReader.read() = CheckExceptionInstruction(
            namespace = readShort(),
            identifier = readShort()
        )
    }
}

public object ThrowExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionThrow

    internal object Codec :
        SelfInstructionCodec<ThrowExceptionInstruction>(ThrowExceptionInstruction)
}