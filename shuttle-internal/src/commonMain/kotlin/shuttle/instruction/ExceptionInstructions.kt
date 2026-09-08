package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class CatchInstruction : Instruction()

///////////////////////////////////////////////////////////////////////////
// To
///////////////////////////////////////////////////////////////////////////

public object CatchStart(private val instructionId: Short) : CatchInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CatchStart

    internal object Codec : SelfInstructionCodec<CatchStart>(CatchStart)
}

///////////////////////////////////////////////////////////////////////////
// No-arg
///////////////////////////////////////////////////////////////////////////

public object CatchEnd : CatchInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CatchEnd

    internal object Codec : SelfInstructionCodec<CatchStart>(CatchStart)
}

public object CatchThrow : CatchInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.CatchThrow

    internal object Codec : SelfInstructionCodec<CatchThrow>(CatchThrow)
}

///////////////////////////////////////////////////////////////////////////
// Catch
///////////////////////////////////////////////////////////////////////////

public sealed class CatchEvalInstruction(public val identifier: Short) : Instruction() {

    internal abstract class Codec<I : CatchEvalInstruction>(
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

public class CatchEvalBuiltin(identifier: Short) : CatchEvalInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.CatchBuiltin

    internal object Codec :
        CatchEvalInstruction.Codec<CatchEvalBuiltin>(::CatchEvalBuiltin)
}

public class CatchEvalProxy(identifier: Short) : CatchEvalInstruction(identifier) {

    override val instructionId: InstructionId
        get() = InstructionId.CatchProxy

    internal object Codec :
        CatchEvalInstruction.Codec<CatchEvalProxy>(::CatchEvalProxy)
}