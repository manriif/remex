package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class JumpInstruction(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfFalse

    internal abstract class Codec<I : JumpInstruction>(private val instantiate: (Short) -> I) :
        InstructionCodec<I> {

        override fun BufferWriter.write(value: I) {
            writeShort(value.instructionIndex)
        }

        override fun BufferReader.read(): I = instantiate(
            readShort()
        )
    }
}

public class JumpToInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpTo

    internal companion object Codec : JumpInstruction.Codec<JumpToInstruction>(::JumpToInstruction)
}

public class JumpIfFalseInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfFalse

    internal companion object Codec :
        JumpInstruction.Codec<JumpIfFalseInstruction>(::JumpIfFalseInstruction)
}

public class JumpIfTrueInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfTrue

    internal companion object Codec :
        JumpInstruction.Codec<JumpIfTrueInstruction>(::JumpIfTrueInstruction)
}