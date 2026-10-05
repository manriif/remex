package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.number.NumberReferenceInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class LongReferenceImpl(source: StackValueSource) :
    LongReference(),
    NumberReferenceInternal<LongReference>,
    PrimitiveReference<LongReference> by PrimitiveReferenceImpl(source),
    NumberReferenceBase by NumberReferenceBaseImpl(source),
    IntegerNarrowable by IntegerNarrowableImpl(source) {

    override fun Inc(): LongReference =
        LongReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): LongReference =
        LongReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): LongReference = this

    override fun UnaryMinus(): LongReference =
        LongReference(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: ByteReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun And(): LongReference =
        LongReference(operate(Operation.Bitwise.And))

    override fun Or(): LongReference =
        LongReference(operate(Operation.Bitwise.Or))

    override fun Xor(): LongReference =
        LongReference(operate(Operation.Bitwise.Xor))

    override fun Inv(): LongReference =
        LongReference(operate(Operation.Bitwise.Not))

    override fun Shl(bitCount: IntReference): LongReference =
        LongReference(operate(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: IntReference): LongReference =
        LongReference(operate(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: IntReference): LongReference =
        LongReference(operate(bitCount, Operation.Bitwise.Ushr))

    override fun RangeTo(other: LongReference): Int64Range =
        Int64Range(source, other.impl.source)

    override fun RangeUntil(other: LongReference): Int64Range =
        Int64Range(source, other.Dec().impl.source)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun LongReference(source: StackValueSource): LongReference = LongReferenceImpl(source)