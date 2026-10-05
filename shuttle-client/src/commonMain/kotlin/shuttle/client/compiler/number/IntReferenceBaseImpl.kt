package shuttle.client.compiler.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.number.NumberReferenceInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate

internal class IntReferenceBaseImpl(override val source: StackValueSource) :
    StackValueSource.Owner,
    IntReferenceBase,
    IntegerNarrowable by IntegerNarrowableImpl(source) {

    override fun Plus(other: ByteReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): LongReference =
        LongReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        FloatReference(operate(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        DoubleReference(operate(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: IntReference): Int32Range =
        Int32Range(source, other.impl.source)

    override fun RangeUntil(other: IntReference): Int32Range =
        Int32Range(source, other.Dec().impl.source)
}