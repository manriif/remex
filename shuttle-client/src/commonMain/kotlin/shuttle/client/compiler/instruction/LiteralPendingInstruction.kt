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

internal interface LiteralPendingInstruction : PendingInstruction {

    @JvmInline
    value class OfBoolean(private val value: Boolean) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = BooleanLiteralInstruction(value)
    }

    @JvmInline
    value class OfByte(private val value: Byte) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = ByteLiteralInstruction(value)
    }

    @JvmInline
    value class OfShort(private val value: Short) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = ShortLiteralInstruction(value)
    }

    @JvmInline
    value class OfInt(private val value: Int) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = IntLiteralInstruction(value)
    }

    @JvmInline
    value class OfLong(private val value: Long) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = LongLiteralInstruction(value)
    }

    @JvmInline
    value class OfFloat(private val value: Float) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = FloatLiteralInstruction(value)
    }

    @JvmInline
    value class OfDouble(private val value: Double) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = DoubleLiteralInstruction(value)
    }

    @JvmInline
    value class OfChar(private val value: Char) : LiteralPendingInstruction {

        override fun BlockMarkerResolver.resolve() = CharLiteralInstruction(value)
    }
}
