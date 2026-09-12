package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class ExceptionInstruction : Instruction()

public sealed class HandleExceptionInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch / throw
///////////////////////////////////////////////////////////////////////////

public class CatchExceptionInstruction(public val handleInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatch

    internal companion object Codec : InstructionCodec<CatchExceptionInstruction> {

        override fun BufferWriter.write(value: CatchExceptionInstruction) {
            writeShort(value.handleInstructionIndex)
        }

        override fun BufferReader.read(): CatchExceptionInstruction = CatchExceptionInstruction(
            handleInstructionIndex = readShort()
        )
    }
}

public object ThrowExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatch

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