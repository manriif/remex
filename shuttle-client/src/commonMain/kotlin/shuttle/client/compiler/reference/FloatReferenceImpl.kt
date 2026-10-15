package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.FloatReferenceRangeImpl
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.PrimitiveType.Companion.float
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.FloatReferenceRange
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.NumberOperations

internal class FloatReferenceImpl(operand: Operand) :
    FloatReference(),
    PrimitiveReferenceInternal<Float, FloatReference> by PrimitiveReferenceImpl(float, operand),
    NumberOperations<FloatReference> by NumberOperationsImpl(float, operand) {

    override fun Plus(other: ByteReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        double(operation(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other)

    override fun RangeUntil(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other, endExclusive = true)
}