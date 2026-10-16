package shuttle.client.compiler.literal

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.instruction.NullLiteralInstruction

internal object NullLiteralsImpl : NullLiterals {

    fun <P : PrimitiveReference<P>> of(type: PrimitiveType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl(type, NullLiteralInstruction.toOperand())

    override val Boolean: OptionalReference<BooleanReference>
        get() = of(PrimitiveType.boolean)

    override val Byte: OptionalReference<ByteReference>
        get() = of(PrimitiveType.byte)

    override val Short: OptionalReference<ShortReference>
        get() = of(PrimitiveType.short)

    override val Int: OptionalReference<IntReference>
        get() = of(PrimitiveType.int)

    override val Long: OptionalReference<LongReference>
        get() = of(PrimitiveType.long)

    override val Float: OptionalReference<FloatReference>
        get() = of(PrimitiveType.float)

    override val Double: OptionalReference<DoubleReference>
        get() = of(PrimitiveType.double)

    override val Char: OptionalReference<CharReference>
        get() = of(PrimitiveType.char)

    override val String: OptionalReference<StringReference>
        get() = of(PrimitiveType.string)

    override val ByteArray: OptionalReference<ByteArrayReference>
        get() = of(PrimitiveType.byteArray)
}
