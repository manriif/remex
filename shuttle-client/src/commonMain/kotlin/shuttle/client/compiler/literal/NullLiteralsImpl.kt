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
        get() = of(BuiltinType.Boolean)

    override val Byte: OptionalReference<ByteReference>
        get() = of(BuiltinType.Byte)

    override val Short: OptionalReference<ShortReference>
        get() = of(BuiltinType.Short)

    override val Int: OptionalReference<IntReference>
        get() = of(BuiltinType.Int)

    override val Long: OptionalReference<LongReference>
        get() = of(BuiltinType.Long)

    override val Float: OptionalReference<FloatReference>
        get() = of(BuiltinType.Float)

    override val Double: OptionalReference<DoubleReference>
        get() = of(BuiltinType.Double)

    override val Char: OptionalReference<CharReference>
        get() = of(BuiltinType.Char)

    override val String: OptionalReference<StringReference>
        get() = of(BuiltinType.String)

    override val ByteArray: OptionalReference<ByteArrayReference>
        get() = of(BuiltinType.ByteArray)
}
