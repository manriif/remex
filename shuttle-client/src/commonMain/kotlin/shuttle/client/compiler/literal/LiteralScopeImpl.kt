package shuttle.client.compiler.literal

import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.byte
import shuttle.client.compiler.reference.PrimitiveType.Companion.char
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.PrimitiveType.Companion.float
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.PrimitiveType.Companion.long
import shuttle.client.compiler.reference.PrimitiveType.Companion.short
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.LiteralScope

internal object LiteralScopeImpl : LiteralScope {

    override fun Literal(value: Boolean): BooleanReference = boolean(BooleanLiteral(value))

    override fun Literal(value: Byte): ByteReference = byte(ByteLiteral(value))

    override fun Literal(value: Short): ShortReference = short(ShortLiteral(value))

    override fun Literal(value: Int): IntReference = int(IntLiteral(value))

    override fun Literal(value: Long): LongReference = long(LongLiteral(value))

    override fun Literal(value: Float): FloatReference = float(FloatLiteral(value))

    override fun Literal(value: Double): DoubleReference = double(DoubleLiteral(value))

    override fun Literal(value: Char): CharReference = char(CharLiteral(value))
}