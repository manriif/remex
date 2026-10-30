package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntegerNarrowable
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.instruction.DivArithmeticOperationInstruction
import shuttle.instruction.MulArithmeticOperationInstruction
import shuttle.instruction.RemArithmeticOperationInstruction
import shuttle.instruction.SubArithmeticOperationInstruction

internal class IntPromotingImpl(override val operand: Operand) :
    HasOperand,
    IntPromoting,
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    override fun Plus(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, AddArithmeticOperationInstruction))

    override fun Plus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, AddArithmeticOperationInstruction))

    override fun Minus(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, SubArithmeticOperationInstruction))

    override fun Minus(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, SubArithmeticOperationInstruction))

    override fun Times(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, MulArithmeticOperationInstruction))

    override fun Times(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, MulArithmeticOperationInstruction))

    override fun Div(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, DivArithmeticOperationInstruction))

    override fun Div(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, DivArithmeticOperationInstruction))

    override fun Rem(other: ByteReference): IntReference =
        BuiltinType.Int(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: ShortReference): IntReference =
        BuiltinType.Int(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: IntReference): IntReference =
        BuiltinType.Int(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: LongReference): LongReference =
        BuiltinType.Long(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: FloatReference): FloatReference =
        BuiltinType.Float(operation(other, RemArithmeticOperationInstruction))

    override fun Rem(other: DoubleReference): DoubleReference =
        BuiltinType.Double(operation(other, RemArithmeticOperationInstruction))
}