package shuttle.client.compiler.literal

import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ShortReference

internal object LiteralScopeImpl : LiteralScope {

    override fun Literal(value: Boolean): BooleanReference = BooleanReference(BooleanLiteral(value))

    override fun Literal(value: Byte): ByteReference = ByteReference(ByteLiteral(value))

    override fun Literal(value: Short): ShortReference = ShortReference(ShortLiteral(value))

    override fun Literal(value: Int): IntReference = IntReference(IntLiteral(value))

    override fun Literal(value: Long): LongReference = LongReference(LongLiteral(value))

    override fun Literal(value: Float): FloatReference = FloatReference(FloatLiteral(value))

    override fun Literal(value: Double): DoubleReference = DoubleReference(DoubleLiteral(value))

    override fun Literal(value: Char): CharReference = CharReference(CharLiteral(value))
}