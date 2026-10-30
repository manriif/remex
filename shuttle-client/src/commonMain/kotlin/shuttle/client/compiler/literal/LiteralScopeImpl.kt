package shuttle.client.compiler.literal

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.value.Value

internal object LiteralScopeImpl : LiteralScope {

    override val Null: NullLiterals
        get() = NullLiteralsImpl

    override fun Literal(value: Boolean): BooleanReference =
        BuiltinType.Boolean(LiteralOperand(Value.OfBoolean(value)))

    override fun Literal(value: Byte): ByteReference =
        BuiltinType.Byte(LiteralOperand(Value.OfByte(value)))

    override fun Literal(value: Short): ShortReference =
        BuiltinType.Short(LiteralOperand(Value.OfShort(value)))

    override fun Literal(value: Int): IntReference =
        BuiltinType.Int(LiteralOperand(Value.OfInt(value)))

    override fun Literal(value: Long): LongReference =
        BuiltinType.Long(LiteralOperand(Value.OfLong(value)))

    override fun Literal(value: Float): FloatReference =
        BuiltinType.Float(LiteralOperand(Value.OfFloat(value)))

    override fun Literal(value: Double): DoubleReference =
        BuiltinType.Double(LiteralOperand(Value.OfDouble(value)))

    override fun Literal(value: Char): CharReference =
        BuiltinType.Char(LiteralOperand(Value.OfChar(value)))

    override fun Literal(value: String): StringReference =
        BuiltinType.String(LiteralOperand(Value.OfString(value)))

    override fun Literal(value: Boolean?): OptionalReference<BooleanReference> =
        if (value == null) Null.Boolean else Literal(value)

    override fun Literal(value: Byte?): OptionalReference<ByteReference> =
        if (value == null) Null.Byte else Literal(value)

    override fun Literal(value: Short?): OptionalReference<ShortReference> =
        if (value == null) Null.Short else Literal(value)

    override fun Literal(value: Int?): OptionalReference<IntReference> =
        if (value == null) Null.Int else Literal(value)

    override fun Literal(value: Long?): OptionalReference<LongReference> =
        if (value == null) Null.Long else Literal(value)

    override fun Literal(value: Float?): OptionalReference<FloatReference> =
        if (value == null) Null.Float else Literal(value)

    override fun Literal(value: Double?): OptionalReference<DoubleReference> =
        if (value == null) Null.Double else Literal(value)

    override fun Literal(value: Char?): OptionalReference<CharReference> =
        if (value == null) Null.Char else Literal(value)

    override fun Literal(value: String?): OptionalReference<StringReference> =
        if (value == null) Null.String else Literal(value)
}
