package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class JumpIfFalse(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfFalse

    internal companion object Codec : InstructionCodec<JumpIfFalse> {

        override fun BufferWriter.write(value: JumpIfFalse) {
            writeShort(value.instructionIndex)
        }

        override fun BufferReader.read(): JumpIfFalse = JumpIfFalse(
            instructionIndex = readShort()
        )
    }
}

public class JumpIfTrue(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.JumpIfTrue

    internal companion object Codec : InstructionCodec<JumpIfTrue> {

        override fun BufferWriter.write(value: JumpIfTrue) {
            writeShort(value.instructionIndex)
        }

        override fun BufferReader.read(): JumpIfTrue = JumpIfTrue(
            instructionIndex = readShort()
        )
    }
}

public class Jump(public val instructionIndex: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.Jump

    internal companion object Codec : InstructionCodec<Jump> {

        override fun BufferWriter.write(value: Jump) {
            writeShort(value.instructionIndex)
        }

        override fun BufferReader.read(): Jump = Jump(
            instructionIndex = readShort()
        )
    }
}