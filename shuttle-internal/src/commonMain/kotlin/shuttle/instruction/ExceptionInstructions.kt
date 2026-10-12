package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class ExceptionInstruction : Instruction()

public sealed class HandleExceptionInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch
///////////////////////////////////////////////////////////////////////////

public class CatchEnterExceptionInstruction(public val finallyInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionCatchEnter

    internal companion object Codec : InstructionCodec<CatchEnterExceptionInstruction> {

        override fun BufferWriter.write(value: CatchEnterExceptionInstruction) {
            writeShort(value.finallyInstructionIndex)
        }

        override fun BufferReader.read() = CatchEnterExceptionInstruction(
            finallyInstructionIndex = readShort()
        )
    }
}

public class CatchLeaveExceptionInstruction(public val handleInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatchLeave

    internal companion object Codec : InstructionCodec<CatchLeaveExceptionInstruction> {

        override fun BufferWriter.write(value: CatchLeaveExceptionInstruction) {
            writeShort(value.handleInstructionIndex)
        }

        override fun BufferReader.read() = CatchLeaveExceptionInstruction(
            handleInstructionIndex = readShort(),
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Check / Throw
///////////////////////////////////////////////////////////////////////////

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