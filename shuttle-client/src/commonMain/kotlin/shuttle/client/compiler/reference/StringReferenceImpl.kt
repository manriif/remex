package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.ContainsStringOperationInstruction
import shuttle.instruction.EndsWithStringOperationInstruction
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.SizeOperationInstruction
import shuttle.instruction.StartsWithStringOperationInstruction
import shuttle.reference.OptionalReference
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference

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
