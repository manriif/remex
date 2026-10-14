package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public sealed class LiteralInstruction : Instruction()

public data object NullLiteralInstruction : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushNull

    internal object Codec : SelfInstructionCodec<NullLiteralInstruction>(NullLiteralInstruction)
}

public class BooleanLiteralInstruction(public val value: Boolean) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushBoolean

    internal object Codec : InstructionCodec<BooleanLiteralInstruction> {

        override fun BufferWriter.write(value: BooleanLiteralInstruction) {
            writeByte(if (value.value) 1 else 0)
        }

        override fun BufferReader.read(): BooleanLiteralInstruction =
            BooleanLiteralInstruction(readByte() != 0.toByte())
    }
}

public class ByteLiteralInstruction(public val value: Byte) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushByte

    internal object Codec : InstructionCodec<ByteLiteralInstruction> {

        override fun BufferWriter.write(value: ByteLiteralInstruction) {
            writeByte(value.value)
        }

        override fun BufferReader.read(): ByteLiteralInstruction =
            ByteLiteralInstruction(readByte())
    }
}

public class ShortLiteralInstruction(public val value: Short) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushShort

    internal object Codec : InstructionCodec<ShortLiteralInstruction> {

        override fun BufferWriter.write(value: ShortLiteralInstruction) {
            writeShort(value.value)
        }

        override fun BufferReader.read(): ShortLiteralInstruction =
            ShortLiteralInstruction(readShort())
    }
}

public class IntLiteralInstruction(public val value: Int) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushInt

    internal object Codec : InstructionCodec<IntLiteralInstruction> {

        override fun BufferWriter.write(value: IntLiteralInstruction) {
            writeInt(value.value)
        }

        override fun BufferReader.read(): IntLiteralInstruction =
            IntLiteralInstruction(readInt())
    }
}

public class LongLiteralInstruction(public val value: Long) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushLong

    internal object Codec : InstructionCodec<LongLiteralInstruction> {

        override fun BufferWriter.write(value: LongLiteralInstruction) {
            writeLong(value.value)
        }

        override fun BufferReader.read(): LongLiteralInstruction =
            LongLiteralInstruction(readLong())
    }
}

public class FloatLiteralInstruction(public val value: Float) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushFloat

    internal object Codec : InstructionCodec<FloatLiteralInstruction> {

        override fun BufferWriter.write(value: FloatLiteralInstruction) {
            writeInt(value.value.toRawBits())
        }

        override fun BufferReader.read(): FloatLiteralInstruction =
            FloatLiteralInstruction(Float.fromBits(readInt()))
    }
}

public class DoubleLiteralInstruction(public val value: Double) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushDouble

    internal object Codec : InstructionCodec<DoubleLiteralInstruction> {

        override fun BufferWriter.write(value: DoubleLiteralInstruction) {
            writeLong(value.value.toRawBits())
        }

        override fun BufferReader.read(): DoubleLiteralInstruction =
            DoubleLiteralInstruction(Double.fromBits(readLong()))
    }
}

public class CharLiteralInstruction(public val value: Char) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushChar

    internal object Codec : InstructionCodec<CharLiteralInstruction> {

        override fun BufferWriter.write(value: CharLiteralInstruction) {
            writeShort(value.value.code.toShort())
        }

        override fun BufferReader.read(): CharLiteralInstruction =
            CharLiteralInstruction(readShort().toInt().and(0xFFFF).toChar())
    }
}