package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.literal.LiteralScope
import shuttle.internal.value.ValueType
import shuttle.reference.OptionalReference
import shuttle.reference.BuiltinReference
import shuttle.reference.BooleanReference
import shuttle.reference.StringReference

// A non-null builtin, an optional of itself whose check is its value.
internal class BuiltinReferenceImpl<P : BuiltinReference<P>>(
    override val type: BuiltinType<*, P>,
    override val operand: Operand
) : BuiltinReferenceInternal<P> {

    override val valueType: ValueType<*>
        get() = type.valueType

    private val optional: OptionalReferenceImpl<P>
        get() = OptionalReferenceImpl.of(type, operand)

    override fun withOperand(operand: Operand): P = type(operand)

    override fun ToString(): StringReference = optional.ToString()

    override fun Equals(other: OptionalReference<P>): BooleanReference = optional.Equals(other)

    override fun NotEquals(other: OptionalReference<P>): BooleanReference =
        optional.NotEquals(other)

    override fun IsNull(): BooleanReference = optional.IsNull()

    override fun IsNotNull(): BooleanReference = optional.IsNotNull()

    override fun OrElse(fallback: P): P = type(operand)

    override fun OrElse(fallback: OptionalReference<P>): OptionalReference<P> = optional

    override fun OrThrow(): P = type(operand)

    override fun <M> Let(transform: LiteralScope.(P) -> M): OptionalReference<M> =
        optional.Let(transform)

    override fun toString(): String = referenceToString()
}
