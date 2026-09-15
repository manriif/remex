package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.BooleanLiteralInstruction
import shuttle.instruction.ByteLiteralInstruction
import shuttle.instruction.CharLiteralInstruction
import shuttle.instruction.DoubleLiteralInstruction
import shuttle.instruction.FloatLiteralInstruction
import shuttle.instruction.IntLiteralInstruction
import shuttle.instruction.LongLiteralInstruction
import shuttle.instruction.ShortLiteralInstruction
import kotlin.jvm.JvmInline

internal interface LiteralInstructionResolver : InstructionResolver {

    @JvmInline
    value class OfBoolean(private val value: Boolean) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = BooleanLiteralInstruction(value)
    }

    @JvmInline
    value class OfByte(private val value: Byte) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = ByteLiteralInstruction(value)
    }

    @JvmInline
    value class OfShort(private val value: Short) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = ShortLiteralInstruction(value)
    }

    @JvmInline
    value class OfInt(private val value: Int) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = IntLiteralInstruction(value)
    }

    @JvmInline
    value class OfLong(private val value: Long) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = LongLiteralInstruction(value)
    }

    @JvmInline
    value class OfFloat(private val value: Float) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = FloatLiteralInstruction(value)
    }

    @JvmInline
    value class OfDouble(private val value: Double) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = DoubleLiteralInstruction(value)
    }

    @JvmInline
    value class OfChar(private val value: Char) : LiteralInstructionResolver {

        override fun BlockMarkerResolver.resolve() = CharLiteralInstruction(value)
    }
}
