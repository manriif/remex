package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.number.NumberReferenceInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class DoubleReferenceImpl(source: StackValueSource) :
    DoubleReference(),
    NumberReferenceInternal<DoubleReference>,
    PrimitiveReference<DoubleReference> by PrimitiveReferenceImpl(source),
    NumberReferenceBase by NumberReferenceBaseImpl(source) {

    override fun Inc(): DoubleReference =
        DoubleReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): DoubleReference =
        DoubleReference(operate(Operation.Arithmetic.Dec))

    override fun UnaryPlus(): DoubleReference = this

    override fun UnaryMinus(): DoubleReference =
        DoubleReference(operate(Operation.Arithmetic.Neg))

    override fun Plus(other: ByteReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: DoubleReference): Float64Range =
        Float64Range(source, other.impl.source)

    override fun RangeUntil(other: DoubleReference): Float64Range =
        Float64Range(source, other.Dec().impl.source)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun DoubleReference(source: StackValueSource): DoubleReference =
    DoubleReferenceImpl(source)
