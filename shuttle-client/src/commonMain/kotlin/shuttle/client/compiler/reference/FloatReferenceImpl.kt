package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.enumerable.FloatReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.enumerable.FloatReferenceRange
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.NumberOperations

internal class FloatReferenceImpl(operand: Operand) :
    FloatReference(),
    BuiltinReferenceInternal<FloatReference> by BuiltinReferenceImpl(BuiltinType.Float, operand),
    NumberOperations<FloatReference> by NumberOperationsImpl(BuiltinType.Float, operand) {

    override fun Plus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))

    override fun RangeTo(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other)

    override fun RangeUntil(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other, endExclusive = true)
}