package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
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
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReferenceInternal<P : PrimitiveReference<P>> :
    ReferenceInternal<P>,
    PrimitiveReference<P> {

    val type: PrimitiveType<*, P>

    override val valueType: ValueType<*>
        get() = type.valueType

    override fun withOperand(operand: Operand): P = type(operand)

    override fun Equals(other: OptionalReference<P>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Eq))

    override fun NotEquals(other: OptionalReference<P>): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Neq))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun IsNull(): BooleanReference =
        boolean(operation(Operation.Comparison.IsNull))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun IsNotNull(): BooleanReference =
        boolean(operation(Operation.Comparison.IsNotNull))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: P): P =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: OptionalReference<P>): P =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrThrow(): P =
        type(RequireNotNullOperand(operand))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun <M : PrimitiveReference<M>> Map(
        transform: LiteralScope.(P) -> M
    ): M = map(type, operand, transform)

    companion object {

        val <R : PrimitiveReference<R>> PrimitiveReference<R>.impl: PrimitiveReferenceInternal<R>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }
    }
}

internal class PrimitiveReferenceImpl<P : PrimitiveReference<P>>(
    override val type: PrimitiveType<*, P>,
    override val operand: Operand
) : PrimitiveReferenceInternal<P>

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReferenceImpl<R : PrimitiveReference<R>>(
    private val type: PrimitiveType<*, R>,
    override val operand: Operand
) : ReferenceInternal<OptionalReference<R>>,
    OptionalReference<R> {

    override val valueType: ValueType<*>
        get() = ValueType.nullable(type.valueType)

    override fun withOperand(operand: Operand): OptionalReference<R> =
        OptionalReferenceImpl(type, operand)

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

    override fun OrElse(fallback: OptionalReference<R>): OptionalReference<R> =
        OptionalReferenceImpl(type, OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun OrThrow(): R =
        type(RequireNotNullOperand(operand))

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