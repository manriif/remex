package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.operand.MapOperand
import shuttle.client.compiler.reference.operand.OrElseOperand
import shuttle.client.compiler.reference.operand.RequireNotNullOperand
import shuttle.client.compiler.reference.operand.SlotOperand
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.NON_NULL_MESSAGE
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.OptionalReferenceInternal
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.BuiltinReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.referenceToString
import shuttle.instruction.EqComparisonOperationInstruction
import shuttle.instruction.IsNotNullComparisonOperationInstruction
import shuttle.instruction.IsNullComparisonOperationInstruction
import shuttle.instruction.NeqComparisonOperationInstruction
import shuttle.instruction.StringConversionInstruction
import shuttle.value.ValueType

///////////////////////////////////////////////////////////////////////////
// Base
///////////////////////////////////////////////////////////////////////////

internal abstract class OptionalReferenceBase<R : BuiltinReference<R>, out S : Reference>(
    val type: BuiltinType<*, R>,
    final override val operand: Operand
) : OptionalReferenceInternal<R, S> {

    override fun ToString(): StringReference =
        BuiltinType.String(operation(StringConversionInstruction))

    override fun IsNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNullComparisonOperationInstruction))

    override fun IsNotNull(): BooleanReference =
        BuiltinType.Boolean(operation(IsNotNullComparisonOperationInstruction))

    override fun Equals(other: OptionalReference<R>): BooleanReference =
        BuiltinType.Boolean(operation(other.referenceImpl, EqComparisonOperationInstruction))

    override fun NotEquals(other: OptionalReference<R>): BooleanReference =
        BuiltinType.Boolean(operation(other.referenceImpl, NeqComparisonOperationInstruction))

    override fun OrElse(fallback: R): R =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun OrThrow(): R =
        type(RequireNotNullOperand(operand))

    final override fun toString(): String = referenceToString()
}

private fun <R : BuiltinReference<R>, M : BuiltinReference<M>> map(
    type: BuiltinType<*, R>,
    operand: Operand,
    transform: LiteralScope.(R) -> M
): M {
    val slot = SlotOperand()
    val result = transform(LiteralScopeImpl, type(slot)).impl
    return result.type(MapOperand(operand, type.valueType, slot, result.operand))
}

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

internal class OptionalReferenceImpl<R : BuiltinReference<R>>(
    type: BuiltinType<*, R>,
    operand: Operand
) : OptionalReferenceBase<R, OptionalReference<R>>(type, operand){

    override val valueType: ValueType<*>
        get() = ValueType.nullable(type.valueType)

    override fun withOperand(operand: Operand): OptionalReference<R> =
        OptionalReferenceImpl(type, operand)

    override fun OrElse(fallback: OptionalReference<R>): OptionalReference<R> =
        OptionalReferenceImpl(type, OrElseOperand(operand, fallback.referenceImpl.operand))

    override fun <M : BuiltinReference<M>> Map(
        transform: LiteralScope.(R) -> M
    ): OptionalReference<M> {
        val result = map(type, operand, transform).impl
        return OptionalReferenceImpl(result.type, result.operand)
    }
}

///////////////////////////////////////////////////////////////////////////
// Primitives
///////////////////////////////////////////////////////////////////////////

internal class BuiltinReferenceImpl<P : BuiltinReference<P>>(
    type: BuiltinType<*, P>,
    operand: Operand
) : OptionalReferenceBase<P, P>(type, operand),
    BuiltinReferenceInternal<P> {

    override val valueType: ValueType<*>
        get() = type.valueType

    override fun withOperand(operand: Operand): P = type(operand)

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun OrElse(fallback: OptionalReference<P>): P =
        type(OrElseOperand(operand, fallback.referenceImpl.operand))

    @Deprecated(NON_NULL_MESSAGE, level = DeprecationLevel.HIDDEN)
    override fun <M : BuiltinReference<M>> Map(
        transform: LiteralScope.(P) -> M
    ): M = map(type, operand, transform)
}