package shuttle.client.compiler.literal

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.instruction.LiteralPendingInstruction
import kotlin.jvm.JvmInline

@JvmInline
internal value class BooleanLiteral(private val value: Boolean) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfBoolean(value))
    }
}

@JvmInline
internal value class ByteLiteral(private val value: Byte) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfByte(value))
    }
}

@JvmInline
internal value class ShortLiteral(private val value: Short) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfShort(value))
    }
}

@JvmInline
internal value class IntLiteral(private val value: Int) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfInt(value))
    }
}

@JvmInline
internal value class LongLiteral(private val value: Long) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfLong(value))
    }
}

@JvmInline
internal value class FloatLiteral(private val value: Float) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfFloat(value))
    }
}

@JvmInline
internal value class DoubleLiteral(private val value: Double) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfDouble(value))
    }
}

@JvmInline
internal value class CharLiteral(private val value: Char) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LiteralPendingInstruction.OfChar(value))
    }
}
