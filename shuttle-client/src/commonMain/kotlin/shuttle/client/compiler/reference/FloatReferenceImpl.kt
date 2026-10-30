package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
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
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction

internal class FloatReferenceImpl(operand: Operand) :
    FloatReference(),
    BuiltinReferenceInternal<FloatReference> by BuiltinReferenceImpl(BuiltinType.Float, operand),
    NumberOperations<FloatReference> by NumberOperationsImpl(BuiltinType.Float, operand) {

    override fun Plus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    override fun Minus(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    override fun Times(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    override fun Div(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    override fun Rem(other: ByteReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: ShortReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: IntReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: LongReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))

    override fun RangeTo(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other)

    override fun RangeUntil(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other, endExclusive = true)
}