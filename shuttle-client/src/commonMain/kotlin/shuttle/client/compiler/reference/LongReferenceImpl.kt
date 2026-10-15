package shuttle.client.compiler.reference

import shuttle.client.compiler.block.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.LongReferenceRangeImpl
import shuttle.client.compiler.enumerable.ProgressionImpl
import shuttle.client.compiler.enumerable.ProgressionKind
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.PrimitiveType.Companion.float
import shuttle.client.compiler.reference.PrimitiveType.Companion.long
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.Progression
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntegerNarrowable
import shuttle.client.dsl.reference.capability.NumberOperations

internal class LongReferenceImpl(operand: Operand) :
    LongReference(),
    PrimitiveReferenceInternal<Long, LongReference> by PrimitiveReferenceImpl(long, operand),
    NumberOperations<LongReference> by NumberOperationsImpl(long, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    override fun Plus(other: ByteReference): LongReference =
        long(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): LongReference =
        long(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): LongReference =
        long(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): LongReference =
        long(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): LongReference =
        long(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): LongReference =
        long(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): LongReference =
        long(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): LongReference =
        long(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): LongReference =
        long(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): LongReference =
        long(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): LongReference =
        long(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): LongReference =
        long(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): LongReference =
        long(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): LongReference =
        long(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): LongReference =
        long(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): LongReference =
        long(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): LongReference =
        long(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): LongReference =
        long(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): LongReference =
        long(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): LongReference =
        long(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun And(other: LongReference): LongReference =
        long(operation(other, Operation.Bitwise.And))

    override fun Or(other: LongReference): LongReference =
        long(operation(other, Operation.Bitwise.Or))

    override fun Xor(other: LongReference): LongReference =
        long(operation(other, Operation.Bitwise.Xor))

    override fun Inv(): LongReference =
        long(operation(Operation.Bitwise.Not))

    override fun Shl(bitCount: IntReference): LongReference =
        long(operation(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: IntReference): LongReference =
        long(operation(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: IntReference): LongReference =
        long(operation(bitCount, Operation.Bitwise.Ushr))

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
