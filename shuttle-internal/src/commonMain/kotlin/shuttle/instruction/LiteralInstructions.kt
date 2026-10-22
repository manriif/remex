package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter
import shuttle.bytecode.Symbols

public sealed class LiteralInstruction : Instruction()

/**
 * Pushes null.
 */
public data object NullLiteralInstruction : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushNull

    override fun toString(symbols: Symbols?): String =
        format("Push null")

    internal object Codec : SelfInstructionCodec<NullLiteralInstruction>(NullLiteralInstruction)
}

/**
 * Pushes the Boolean.
 */
public class BooleanLiteralInstruction(public val value: Boolean) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushBoolean

    override fun toString(symbols: Symbols?): String =
        format("Push $value", value)

    internal object Codec : InstructionCodec<BooleanLiteralInstruction> {

        override fun BufferWriter.write(value: BooleanLiteralInstruction) {
            writeByte(if (value.value) 1 else 0)
        }

        override fun BufferReader.read(): BooleanLiteralInstruction =
            BooleanLiteralInstruction(readByte() != 0.toByte())
    }
}

/**
 * Pushes the Byte.
 */
public class ByteLiteralInstruction(public val value: Byte) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushByte

    override fun toString(symbols: Symbols?): String =
        format("Push the Byte $value", value)

    internal object Codec : InstructionCodec<ByteLiteralInstruction> {

        override fun BufferWriter.write(value: ByteLiteralInstruction) {
            writeByte(value.value)
        }

        override fun BufferReader.read(): ByteLiteralInstruction =
            ByteLiteralInstruction(readByte())
    }
}

/**
 * Pushes the Short.
 */
public class ShortLiteralInstruction(public val value: Short) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushShort

    override fun toString(symbols: Symbols?): String =
        format("Push the Short $value", value)

    internal object Codec : InstructionCodec<ShortLiteralInstruction> {

        override fun BufferWriter.write(value: ShortLiteralInstruction) {
            writeShort(value.value)
        }

        override fun BufferReader.read(): ShortLiteralInstruction =
            ShortLiteralInstruction(readShort())
    }
}

/**
 * Pushes the Int.
 */
public class IntLiteralInstruction(public val value: Int) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushInt

    override fun toString(symbols: Symbols?): String =
        format("Push $value", value)

    internal object Codec : InstructionCodec<IntLiteralInstruction> {

        override fun BufferWriter.write(value: IntLiteralInstruction) {
            writeInt(value.value)
        }

        override fun BufferReader.read(): IntLiteralInstruction =
            IntLiteralInstruction(readInt())
    }
}

/**
 * Pushes the Long.
 */
public class LongLiteralInstruction(public val value: Long) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushLong

    override fun toString(symbols: Symbols?): String =
        format("Push ${value}L", value)

    internal object Codec : InstructionCodec<LongLiteralInstruction> {

        override fun BufferWriter.write(value: LongLiteralInstruction) {
            writeLong(value.value)
        }

        override fun BufferReader.read(): LongLiteralInstruction =
            LongLiteralInstruction(readLong())
    }
}

/**
 * Pushes the Float.
 */
public class FloatLiteralInstruction(public val value: Float) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushFloat

    override fun toString(symbols: Symbols?): String =
        format("Push ${value}f", value)

    internal object Codec : InstructionCodec<FloatLiteralInstruction> {

        override fun BufferWriter.write(value: FloatLiteralInstruction) {
            writeInt(value.value.toRawBits())
        }

        override fun BufferReader.read(): FloatLiteralInstruction =
            FloatLiteralInstruction(Float.fromBits(readInt()))
    }
}

/**
 * Pushes the Double.
 */
public class DoubleLiteralInstruction(public val value: Double) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushDouble

    override fun toString(symbols: Symbols?): String =
        format("Push $value", value)

    internal object Codec : InstructionCodec<DoubleLiteralInstruction> {

        override fun BufferWriter.write(value: DoubleLiteralInstruction) {
            writeLong(value.value.toRawBits())
        }

        override fun BufferReader.read(): DoubleLiteralInstruction =
            DoubleLiteralInstruction(Double.fromBits(readLong()))
    }
}

/**
 * Pushes the Char.
 */
public class CharLiteralInstruction(public val value: Char) : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushChar

    override fun toString(symbols: Symbols?): String =
        format("Push '$value'", value.code)

    internal object Codec : InstructionCodec<CharLiteralInstruction> {

        override fun BufferWriter.write(value: CharLiteralInstruction) {
            writeShort(value.value.code.toShort())
        }

        override fun BufferReader.read(): CharLiteralInstruction =
            CharLiteralInstruction(readShort().toInt().and(0xFFFF).toChar())
    }
}