package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.ContainsStringOperationInstruction
import remex.internal.instruction.EndsWithStringOperationInstruction
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.internal.instruction.StartsWithStringOperationInstruction
import remex.reference.OptionalReference
import remex.reference.BooleanReference
import remex.reference.IntReference
import remex.reference.CharReference
import remex.reference.StringReference

internal class StringReferenceImpl(operand: Operand) :
    StringReference,
    BuiltinReferenceInternal<StringReference> by BuiltinReferenceImpl(BuiltinType.String, operand) {

    val Length: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    fun Get(index: IntReference): CharReference =
        BuiltinType.Char(operation(index.referenceImpl, GetOperationInstruction))

    fun Get(index: Int): CharReference = Get(LiteralScopeImpl.Literal(index))

    fun IsEmpty(): BooleanReference =
        Length.impl.Equals(LiteralScopeImpl.Literal(0))

    fun IsNotEmpty(): BooleanReference =
        Length.impl.NotEquals(LiteralScopeImpl.Literal(0))

    fun Contains(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, ContainsStringOperationInstruction(ignoreCase)))

    fun Contains(other: String, ignoreCase: Boolean): BooleanReference =
        Contains(LiteralScopeImpl.Literal(other), ignoreCase)

    fun StartsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, StartsWithStringOperationInstruction(ignoreCase)))

    fun StartsWith(other: String, ignoreCase: Boolean): BooleanReference =
        StartsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    fun EndsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, EndsWithStringOperationInstruction(ignoreCase)))

    fun EndsWith(other: String, ignoreCase: Boolean): BooleanReference =
        EndsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    fun LessThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    fun LessThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    fun GreaterThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    fun GreaterThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    fun Plus(other: OptionalReference<*>): StringReference =
        BuiltinType.String(operation(other.referenceImpl, AddArithmeticOperationInstruction))

    fun Plus(other: String): StringReference =
        Plus(LiteralScopeImpl.Literal(other))

    override fun toString(): String = referenceToString()
}

internal val StringReference.impl: StringReferenceImpl
    get() = resolved()
