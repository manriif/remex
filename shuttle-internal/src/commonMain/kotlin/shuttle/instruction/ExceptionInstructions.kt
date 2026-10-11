package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class ExceptionInstruction : Instruction()

public sealed class HandleExceptionInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch / throw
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

public object ThrowExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionThrow

    internal object Codec :
        SelfInstructionCodec<ThrowExceptionInstruction>(ThrowExceptionInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Check
///////////////////////////////////////////////////////////////////////////

public sealed class CheckExceptionInstruction(public val identifier: Short) :
    HandleExceptionInstruction() {

    internal abstract class Codec<I : CheckExceptionInstruction>(
        private val instantiate: (Short) -> I
    ) : InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.identifier)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

public class BuiltinCheckExceptionInstruction(identifier: Short) :
    CheckExceptionInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheckBuiltin

    internal object Codec : CheckExceptionInstruction.Codec<BuiltinCheckExceptionInstruction>(
        ::BuiltinCheckExceptionInstruction
    )
}

public class ProxyCheckExceptionInstruction(identifier: Short) :
    CheckExceptionInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheckProxy

    internal object Codec : CheckExceptionInstruction.Codec<ProxyCheckExceptionInstruction>(
        ::ProxyCheckExceptionInstruction
    )
}