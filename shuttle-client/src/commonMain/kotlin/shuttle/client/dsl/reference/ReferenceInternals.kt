package shuttle.client.dsl.reference

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.operand.MapOperand
import shuttle.client.compiler.reference.operand.OrElseOperand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.operand.RequireNotNullOperand
import shuttle.client.compiler.reference.operand.SlotOperand
import shuttle.client.dsl.LiteralScope
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.value.ValueType

internal sealed interface ReferenceInternal<R : Reference<R>> : Reference<R>, HasOperand {

    val valueType: ValueType<*>

    fun withOperand(operand: Operand): R

    companion object {

        val <R : Reference<R>> Reference<R>.referenceImpl: ReferenceInternal<R>
            get() = when (this) {
                is ReferenceInternal -> this
            }

        val Reference<*>.referenceImpl: ReferenceInternal<*>
            get() = when (this) {
                is ReferenceInternal -> this
            }
    }
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal interface PrimitiveReferenceInternal<T : Any, P : PrimitiveReference<T, P>> :
    ReferenceInternal<P>,
    PrimitiveReference<T, P> {

    val type: PrimitiveType<T, P>

    override val valueType: ValueType<T>
        get() = type.valueType

    override fun withOperand(operand: Operand): P = type(operand)

    override fun Equals(other: P): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Eq))

    override fun NotEquals(other: P): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Neq))

    override fun AsOptional(): OptionalReference<P> =
        OptionalReferenceImpl(type, operand)

    companion object {

        val <T : Any, R : PrimitiveReference<T, R>> PrimitiveReference<T, R>.impl: PrimitiveReferenceInternal<T, R>
            get() = when (this) {
                is PrimitiveReferenceInternal -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T : Any, P : PrimitiveReference<T, P>>(
    override val type: PrimitiveType<T, P>,
    override val operand: Operand
) : PrimitiveReferenceInternal<T, P>

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReferenceImpl<T : Any, R : PrimitiveReference<T, R>>(
    private val type: PrimitiveType<T, R>,
    override val operand: Operand
) : ReferenceInternal<OptionalReference<R>>,
    OptionalReference<R> {

    override val valueType: ValueType<T?>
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

    override fun Equals(other: R): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Eq))

    override fun NotEquals(other: R): BooleanReference =
        boolean(operation(other.referenceImpl, Operation.Comparison.Neq))

    override fun OrElse(fallback: R): R =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun OrElse(fallback: OptionalReference<R>): OptionalReference<R> =
        OptionalReferenceImpl(type, OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun OrThrow(): R =
        type(RequireNotNullOperand(operand))

    override fun <U : Any, M : PrimitiveReference<U, M>> Map(
        transform: LiteralScope.(R) -> M
    ): OptionalReference<M> {
        val slot = SlotOperand()
        val result = transform(LiteralScopeImpl, type(slot)).impl
        val operand = MapOperand(operand, type.valueType, slot, result.operand)

        return OptionalReferenceImpl(result.type, operand)
    }
}