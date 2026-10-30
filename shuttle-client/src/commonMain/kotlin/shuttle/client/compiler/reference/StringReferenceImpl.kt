package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.StringReference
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

internal class StringReferenceImpl(operand: Operand) :
    StringReference(),
    BuiltinReferenceInternal<StringReference> by BuiltinReferenceImpl(BuiltinType.String, operand) {

    override val Length: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    override fun Get(index: IntReference): CharReference =
        BuiltinType.Char(operation(index.referenceImpl, GetOperationInstruction))

    override fun Get(index: Int): CharReference = Get(LiteralScopeImpl.Literal(index))

    override fun IsEmpty(): BooleanReference =
        Length.Equals(LiteralScopeImpl.Literal(0))

    override fun IsNotEmpty(): BooleanReference =
        Length.NotEquals(LiteralScopeImpl.Literal(0))

    override fun Contains(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, ContainsStringOperationInstruction(ignoreCase)))

    override fun Contains(other: String, ignoreCase: Boolean): BooleanReference =
        Contains(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun StartsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, StartsWithStringOperationInstruction(ignoreCase)))

    override fun StartsWith(other: String, ignoreCase: Boolean): BooleanReference =
        StartsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun EndsWith(other: StringReference, ignoreCase: Boolean): BooleanReference =
        BuiltinType.Boolean(operation(other, EndsWithStringOperationInstruction(ignoreCase)))

    override fun EndsWith(other: String, ignoreCase: Boolean): BooleanReference =
        EndsWith(LiteralScopeImpl.Literal(other), ignoreCase)

    override fun LessThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    override fun LessThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    override fun GreaterThan(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    override fun GreaterThanOrEqual(other: StringReference): BooleanReference =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    override fun Plus(other: OptionalReference<*>): StringReference =
        BuiltinType.String(operation(other.referenceImpl, AddArithmeticOperationInstruction))

    override fun Plus(other: String): StringReference =
        Plus(LiteralScopeImpl.Literal(other))
}