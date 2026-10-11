package shuttle.client.compiler.literal

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.LiteralInstructionResolver
import kotlin.jvm.JvmInline

@JvmInline
internal value class BooleanLiteral(private val value: Boolean) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfBoolean(value))
    }
}

@JvmInline
internal value class ByteLiteral(private val value: Byte) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfByte(value))
    }
}

@JvmInline
internal value class ShortLiteral(private val value: Short) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfShort(value))
    }
}

@JvmInline
internal value class IntLiteral(private val value: Int) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfInt(value))
    }
}

@JvmInline
internal value class LongLiteral(private val value: Long) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfLong(value))
    }
}

@JvmInline
internal value class FloatLiteral(private val value: Float) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfFloat(value))
    }
}

@JvmInline
internal value class DoubleLiteral(private val value: Double) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfDouble(value))
    }
}

@JvmInline
internal value class CharLiteral(private val value: Char) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(LiteralInstructionResolver.OfChar(value))
    }
}
