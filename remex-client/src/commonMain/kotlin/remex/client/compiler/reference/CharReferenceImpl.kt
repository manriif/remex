package remex.client.compiler.reference

import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.range.CharReferenceRangeImpl
import remex.client.compiler.range.ProgressionImpl
import remex.client.compiler.range.ProgressionKind
import remex.client.dsl.range.CharReferenceRange
import remex.client.dsl.range.Progression
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.IntConversionInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.IntReference
import remex.reference.CharReference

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
