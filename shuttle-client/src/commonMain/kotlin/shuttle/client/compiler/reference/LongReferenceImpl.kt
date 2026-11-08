package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.reference.capability.BitwiseOperable
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.enumerable.LongReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.compiler.reference.capability.IntegerNarrowable
import shuttle.client.compiler.reference.capability.Numeric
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
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference

internal class LongReferenceImpl(operand: Operand) :
    LongReference,
    BuiltinReferenceInternal<LongReference> by BuiltinReferenceImpl(BuiltinType.Long, operand),
    Numeric<LongReference> by NumericImpl(BuiltinType.Long, operand),
    BitwiseOperable<LongReference>,
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    fun Plus(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    fun Minus(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    fun Times(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    fun Div(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    fun Rem(other: ByteReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: ShortReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: IntReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    fun Rem(other: DoubleReference): DoubleReference =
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

    fun RangeTo(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other)

    fun RangeUntil(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other, endExclusive = true)

    fun DownTo(other: LongReference): Progression<LongReference, LongReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1L), ProgressionKind.DownTo)

    fun RangeTo(other: ByteReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: ByteReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: ByteReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    fun RangeTo(other: ShortReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: ShortReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: ShortReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    fun RangeTo(other: IntReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: IntReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: IntReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    override fun toString(): String = referenceToString()
}

internal val LongReference.impl: LongReferenceImpl
    get() = resolved()
