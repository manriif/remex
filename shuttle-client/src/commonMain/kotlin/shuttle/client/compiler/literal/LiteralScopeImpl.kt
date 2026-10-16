package shuttle.client.compiler.literal

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.PrimitiveType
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
import shuttle.instruction.BooleanLiteralInstruction
import shuttle.instruction.ByteLiteralInstruction
import shuttle.instruction.CharLiteralInstruction
import shuttle.instruction.DoubleLiteralInstruction
import shuttle.instruction.FloatLiteralInstruction
import shuttle.instruction.IntLiteralInstruction
import shuttle.instruction.LongLiteralInstruction
import shuttle.instruction.ShortLiteralInstruction

internal object LiteralScopeImpl : LiteralScope {

    override val Null: NullLiterals
        get() = NullLiteralsImpl

    override fun Literal(value: Boolean): BooleanReference =
        PrimitiveType.boolean(BooleanLiteralInstruction(value).toOperand())

    override fun Literal(value: Byte): ByteReference =
        PrimitiveType.byte(ByteLiteralInstruction(value).toOperand())

    override fun Literal(value: Short): ShortReference =
        PrimitiveType.short(ShortLiteralInstruction(value).toOperand())

    override fun Literal(value: Int): IntReference =
        PrimitiveType.int(IntLiteralInstruction(value).toOperand())

    override fun Literal(value: Long): LongReference =
        PrimitiveType.long(LongLiteralInstruction(value).toOperand())

    override fun Literal(value: Float): FloatReference =
        PrimitiveType.float(FloatLiteralInstruction(value).toOperand())

    override fun Literal(value: Double): DoubleReference =
        PrimitiveType.double(DoubleLiteralInstruction(value).toOperand())

    override fun Literal(value: Char): CharReference =
        PrimitiveType.char(CharLiteralInstruction(value).toOperand())

    override fun Literal(value: String): StringReference =
        PrimitiveType.string(StringLiteralOperand(value))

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
