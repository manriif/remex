package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class JumpInstruction(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = JumpIfFalse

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
        get() = JumpTo

    internal companion object Codec : JumpInstruction.Codec<ToJumpInstruction>(::ToJumpInstruction)
}

public class IfFalseJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfFalse

    internal companion object Codec :
        JumpInstruction.Codec<IfFalseJumpInstruction>(::IfFalseJumpInstruction)
}

public class IfTrueJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfTrue

    internal companion object Codec :
        JumpInstruction.Codec<IfTrueJumpInstruction>(::IfTrueJumpInstruction)
}

public class IfNullJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfNull

    internal companion object Codec :
        JumpInstruction.Codec<IfNullJumpInstruction>(::IfNullJumpInstruction)
}

public class IfNotNullJumpInstruction(instructionIndex: Short) : JumpInstruction(instructionIndex) {

    override val instructionId: InstructionId
        get() = JumpIfNotNull

    internal companion object Codec :
        JumpInstruction.Codec<IfNotNullJumpInstruction>(::IfNotNullJumpInstruction)
}