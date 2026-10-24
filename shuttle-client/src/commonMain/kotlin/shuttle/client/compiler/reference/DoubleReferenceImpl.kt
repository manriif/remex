package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.DoubleReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.DoubleReferenceRange
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.NumberOperations

internal class DoubleReferenceImpl(operand: Operand) :
    DoubleReference(),
    BuiltinReferenceInternal<DoubleReference> by BuiltinReferenceImpl(BuiltinType.Double, operand),
    NumberOperations<DoubleReference> by NumberOperationsImpl(BuiltinType.Double, operand) {

    override fun Plus(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other)

    override fun RangeUntil(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other, endExclusive = true)
}