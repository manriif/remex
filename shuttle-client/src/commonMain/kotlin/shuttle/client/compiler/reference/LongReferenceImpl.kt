package shuttle.client.compiler.reference

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.LongReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntegerNarrowable
import shuttle.client.dsl.reference.capability.NumberOperations
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.AndBitwiseOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.NotBitwiseOperationInstruction
import shuttle.instruction.OrBitwiseOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.ShlShiftBitwiseOperationInstruction
import shuttle.instruction.ShrShiftBitwiseOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction
import shuttle.instruction.UshrShiftBitwiseOperationInstruction
import shuttle.instruction.XorBitwiseOperationInstruction

internal class LongReferenceImpl(operand: Operand) :
    LongReference(),
    BuiltinReferenceInternal<LongReference> by BuiltinReferenceImpl(BuiltinType.Long, operand),
    NumberOperations<LongReference> by NumberOperationsImpl(BuiltinType.Long, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    override fun Plus(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    override fun Minus(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    override fun Times(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    override fun Div(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    override fun Rem(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    override fun And(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, AndBitwiseOperationInstruction))

    override fun Or(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, OrBitwiseOperationInstruction))

    override fun Xor(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, XorBitwiseOperationInstruction))

    override fun Inv(): LongReference =
        BuiltinType.Long(operation(NotBitwiseOperationInstruction))

    override fun Shl(bitCount: IntReference): LongReference =
        BuiltinType.Long(operation(bitCount, ShlShiftBitwiseOperationInstruction))

    override fun Shr(bitCount: IntReference): LongReference =
        BuiltinType.Long(operation(bitCount, ShrShiftBitwiseOperationInstruction))

    override fun Ushr(bitCount: IntReference): LongReference =
        BuiltinType.Long(operation(bitCount, UshrShiftBitwiseOperationInstruction))

    override fun RangeTo(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other)

    override fun RangeUntil(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other, endExclusive = true)

    override fun DownTo(other: LongReference): Progression<LongReference, LongReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1L), ProgressionKind.DownTo)

    override fun RangeTo(other: ByteReference): LongReferenceRange =
        RangeTo(other.ToLong())

    override fun RangeUntil(other: ByteReference): LongReferenceRange =
        RangeUntil(other.ToLong())

    override fun DownTo(other: ByteReference): Progression<LongReference, LongReference> =
        DownTo(other.ToLong())

    override fun RangeTo(other: ShortReference): LongReferenceRange =
        RangeTo(other.ToLong())

    override fun RangeUntil(other: ShortReference): LongReferenceRange =
        RangeUntil(other.ToLong())

    override fun DownTo(other: ShortReference): Progression<LongReference, LongReference> =
        DownTo(other.ToLong())

    override fun RangeTo(other: IntReference): LongReferenceRange =
        RangeTo(other.ToLong())

    override fun RangeUntil(other: IntReference): LongReferenceRange =
        RangeUntil(other.ToLong())

    override fun DownTo(other: IntReference): Progression<LongReference, LongReference> =
        DownTo(other.ToLong())
}
