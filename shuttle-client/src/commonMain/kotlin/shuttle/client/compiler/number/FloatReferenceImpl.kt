package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.number.NumberReferenceInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class FloatReferenceImpl(source: StackValueSource) :
    FloatReference(),
    NumberReferenceInternal<FloatReference>,
    PrimitiveReference<FloatReference> by PrimitiveReferenceImpl(source),
    NumberReferenceBase by NumberReferenceBaseImpl(source) {

    override fun Inc(): FloatReference =
        FloatReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): FloatReference =
        FloatReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): FloatReference = this

    override fun UnaryMinus(): FloatReference =
        FloatReference(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: ByteReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: FloatReference): Float32Range =
        Float32Range(source, other.impl.source)

    override fun RangeUntil(other: FloatReference): Float32Range =
        Float32Range(source, other.Dec().impl.source)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun FloatReference(source: StackValueSource): FloatReference = FloatReferenceImpl(source)
