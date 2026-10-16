package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.string
import shuttle.client.compiler.reference.operand.MapOperand
import shuttle.client.compiler.reference.operand.OrElseOperand
import shuttle.client.compiler.reference.operand.RequireNotNullOperand
import shuttle.client.compiler.reference.operand.SlotOperand
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.value.ValueType

internal sealed interface ReferenceInternal<out R : Reference> : Reference, HasOperand {

    val valueType: ValueType<*>

    fun withOperand(operand: Operand): R

    companion object {

        @Suppress("UNCHECKED_CAST")
        val <R : Reference> R.referenceImpl: ReferenceInternal<R>
            get() = when (val reference: Reference = this) {
                is ReferenceInternal<*> -> reference as ReferenceInternal<R>
            }
    }
}

///////////////////////////////////////////////////////////////////////////
// Base
///////////////////////////////////////////////////////////////////////////

internal abstract class OptionalReferenceBase<R : PrimitiveReference<R>, out S : Reference>(
    val type: PrimitiveType<*, R>,
    final override val operand: Operand
) : OptionalReference<R>,
    ReferenceInternal<S> {

    override fun ToString(): StringReference =
        string(convert(Conversion.ToString))

    override fun IsNull(): BooleanReference =
        boolean(operation(Operation.Comparison.IsNull))

    override fun IsNotNull(): BooleanReference =
        boolean(operation(Operation.Comparison.IsNotNull))

    override fun Equals(other: OptionalReference<R>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Eq))

    override fun NotEquals(other: OptionalReference<R>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Neq))

    override fun OrElse(fallback: R): R =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun OrThrow(): R =
        type(RequireNotNullOperand(operand))

    final override fun toString(): String = referenceToString()
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReferenceInternal<P : PrimitiveReference<P>> :
    ReferenceInternal<P>,
    PrimitiveReference<P> {

    val type: PrimitiveType<*, P>

    companion object {

        val <R : PrimitiveReference<R>> PrimitiveReference<R>.impl: PrimitiveReferenceInternal<R>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }
    }
}

internal class PrimitiveReferenceImpl<P : PrimitiveReference<P>>(
    type: PrimitiveType<*, P>,
    operand: Operand
) : OptionalReferenceBase<P, P>(type, operand),
    PrimitiveReferenceInternal<P> {

    override val valueType: ValueType<*>
        get() = type.valueType

    override fun withOperand(operand: Operand): P = type(operand)

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: OptionalReference<P>): P =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun <M : PrimitiveReference<M>> Map(
        transform: LiteralScope.(P) -> M
    ): M = map(type, operand, transform)
}

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReferenceImpl<R : PrimitiveReference<R>>(
    type: PrimitiveType<*, R>,
    operand: Operand
) : OptionalReferenceBase<R, OptionalReference<R>>(type, operand) {

    override val valueType: ValueType<*>
        get() = ValueType.nullable(type.valueType)

    override fun withOperand(operand: Operand): OptionalReference<R> =
        OptionalReferenceImpl(type, operand)

    override fun OrElse(fallback: OptionalReference<R>): OptionalReference<R> =
        OptionalReferenceImpl(type, OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun <M : PrimitiveReference<M>> Map(
        transform: LiteralScope.(R) -> M
    ): OptionalReference<M> {
        val result = map(type, operand, transform).impl
        return OptionalReferenceImpl(result.type, result.operand)
    }
}

private fun <R : PrimitiveReference<R>, M : PrimitiveReference<M>> map(
    type: PrimitiveType<*, R>,
    operand: Operand,
    transform: LiteralScope.(R) -> M
): M {
    val slot = SlotOperand()
    val result = transform(LiteralScopeImpl, type(slot)).impl
    return result.type(MapOperand(operand, type.valueType, slot, result.operand))
}