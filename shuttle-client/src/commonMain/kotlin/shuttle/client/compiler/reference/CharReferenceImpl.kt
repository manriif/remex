package shuttle.client.compiler.reference

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.CharReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.DecArithmeticOperationInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction

internal class CharReferenceImpl(operand: Operand) :
    CharReference(),
    BuiltinReferenceInternal<CharReference> by BuiltinReferenceImpl(BuiltinType.Char, operand) {

    override val Code: IntReference
        get() = BuiltinType.Int(operation(IntConversionInstruction))

    override fun Inc(): CharReference =
        BuiltinType.Char(operation(IncArithmeticOperationInstruction))

    override fun Dec(): CharReference =
        BuiltinType.Char(operation(DecArithmeticOperationInstruction))

    override fun Plus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, AddArithmeticOperationInstruction))

    override fun Minus(other: CharReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, SubArithmeticOperationInstruction))

    override fun LessThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    override fun LessThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    override fun GreaterThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    override fun GreaterThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    override fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    override fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    override fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)
}
