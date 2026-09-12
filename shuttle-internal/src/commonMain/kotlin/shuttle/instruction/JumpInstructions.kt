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

public class ToJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpTo

    internal companion object Codec : JumpInstruction.Codec<ToJumpInstruction>(::ToJumpInstruction)
}

public class IfFalseJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfFalse

    internal companion object Codec :
        JumpInstruction.Codec<IfFalseJumpInstruction>(::IfFalseJumpInstruction)
}

public class IfTrueJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfTrue

    internal companion object Codec :
        JumpInstruction.Codec<IfTrueJumpInstruction>(::IfTrueJumpInstruction)
}