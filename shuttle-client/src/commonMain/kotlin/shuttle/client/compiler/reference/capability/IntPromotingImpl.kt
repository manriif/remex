package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntegerNarrowable

internal class IntPromotingImpl(override val operand: Operand) :
    HasOperand,
    IntPromoting,
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    override fun Plus(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Add))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Add))

    override fun Minus(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Sub))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Sub))

    override fun Times(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Mul))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Mul))

    override fun Div(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Div))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Div))

    override fun Rem(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, Operation.Arithmetic.Rem))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, Operation.Arithmetic.Rem))
}