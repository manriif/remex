package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.DoubleReferenceRangeImpl
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.DoubleReferenceRange
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.NumberOperations

internal class DoubleReferenceImpl(operand: Operand) :
    DoubleReference(),
    PrimitiveReferenceInternal<Double, DoubleReference> by PrimitiveReferenceImpl(double, operand),
    NumberOperations<DoubleReference> by NumberOperationsImpl(double, operand) {

    override fun Plus(other: ByteReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other)

    override fun RangeUntil(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other, endExclusive = true)
}