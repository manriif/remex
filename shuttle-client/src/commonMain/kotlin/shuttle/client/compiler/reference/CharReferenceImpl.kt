package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.CharReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.Progression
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
import shuttle.reference.IntReference
import shuttle.reference.CharReference

internal class CharReferenceImpl(operand: Operand) :
    CharReference,
    BuiltinReferenceInternal<CharReference> by BuiltinReferenceImpl(BuiltinType.Char, operand) {

    val Code: IntReference
        get() = BuiltinType.Int(operation(IntConversionInstruction))

    fun Inc(): CharReference =
        BuiltinType.Char(operation(IncArithmeticOperationInstruction))

    fun Dec(): CharReference =
        BuiltinType.Char(operation(DecArithmeticOperationInstruction))

    fun Plus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, AddArithmeticOperationInstruction))

    fun Minus(other: CharReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: IntReference): CharReference =
        BuiltinType.Char(operation(other, SubArithmeticOperationInstruction))

    fun LessThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    fun LessThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    fun GreaterThan(other: CharReference) =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    fun GreaterThanOrEqual(other: CharReference) =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    fun RangeTo(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other)

    fun RangeUntil(other: CharReference): CharReferenceRange =
        CharReferenceRangeImpl(this, other, endExclusive = true)

    fun DownTo(other: CharReference): Progression<CharReference, IntReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1), ProgressionKind.DownTo)

    override fun toString(): String = referenceToString()
}

internal val CharReference.impl: CharReferenceImpl
    get() = resolved()
