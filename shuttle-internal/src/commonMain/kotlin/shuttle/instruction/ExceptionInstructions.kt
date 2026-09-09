package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class ExceptionInstruction : Instruction()

public sealed class ExceptionHandleInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch / throw
///////////////////////////////////////////////////////////////////////////

public class ExceptionCatchInstruction(public val handleInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatch

    internal companion object Codec : InstructionCodec<ExceptionCatchInstruction> {

        override fun BufferWriter.write(value: ExceptionCatchInstruction) {
            writeShort(value.handleInstructionIndex)
        }

        override fun BufferReader.read(): ExceptionCatchInstruction = ExceptionCatchInstruction(
            handleInstructionIndex = readShort()
        )
    }
}

public object ExceptionThrowInstruction : ExceptionHandleInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatch

    internal object Codec :
        SelfInstructionCodec<ExceptionThrowInstruction>(ExceptionThrowInstruction)
}

///////////////////////////////////////////////////////////////////////////
// Check
///////////////////////////////////////////////////////////////////////////

public sealed class ExceptionCheckInstruction(public val identifier: Short) :
    ExceptionHandleInstruction() {

    internal abstract class Codec<I : ExceptionCheckInstruction>(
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

public class ExceptionCheckBuiltinInstruction(identifier: Short) :
    ExceptionCheckInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheckBuiltin

    internal object Codec : ExceptionCheckInstruction.Codec<ExceptionCheckBuiltinInstruction>(
        ::ExceptionCheckBuiltinInstruction
    )
}

public class ExceptionCheckProxyInstruction(identifier: Short) :
    ExceptionCheckInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheckProxy

    internal object Codec : ExceptionCheckInstruction.Codec<ExceptionCheckProxyInstruction>(
        ::ExceptionCheckProxyInstruction
    )
}