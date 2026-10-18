package shuttle.client.compiler.literal

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.BuiltinType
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
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.instruction.NullLiteralInstruction

internal object NullLiteralsImpl : NullLiterals {

    fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl(type, NullLiteralInstruction.toOperand())

    override val Boolean: OptionalReference<BooleanReference>
        get() = of(BuiltinType.boolean)

    override val Byte: OptionalReference<ByteReference>
        get() = of(BuiltinType.byte)

    override val Short: OptionalReference<ShortReference>
        get() = of(BuiltinType.short)

    override val Int: OptionalReference<IntReference>
        get() = of(BuiltinType.int)

    override val Long: OptionalReference<LongReference>
        get() = of(BuiltinType.long)

    override val Float: OptionalReference<FloatReference>
        get() = of(BuiltinType.float)

    override val Double: OptionalReference<DoubleReference>
        get() = of(BuiltinType.double)

    override val Char: OptionalReference<CharReference>
        get() = of(BuiltinType.char)

    override val String: OptionalReference<StringReference>
        get() = of(BuiltinType.string)

    override val ByteArray: OptionalReference<ByteArrayReference>
        get() = of(BuiltinType.byteArray)
}
