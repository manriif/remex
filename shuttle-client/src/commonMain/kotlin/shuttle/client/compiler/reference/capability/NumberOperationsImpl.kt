package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.NumberReference
import shuttle.client.dsl.reference.capability.NumberOperations
import shuttle.instruction.DecArithmeticOperationInstruction
import shuttle.instruction.DoubleConversionInstruction
import shuttle.instruction.FloatConversionInstruction
import shuttle.instruction.GtComparisonOperationInstruction
import shuttle.instruction.GteComparisonOperationInstruction
import shuttle.instruction.IncArithmeticOperationInstruction
import shuttle.instruction.IntConversionInstruction
import shuttle.instruction.LongConversionInstruction
import shuttle.instruction.LtComparisonOperationInstruction
import shuttle.instruction.LteComparisonOperationInstruction
import shuttle.instruction.NegArithmeticOperationInstruction

internal class NumberOperationsImpl<N: NumberReference<N>>(
    private val type: BuiltinType<*, N>,
    override val operand: Operand
) : NumberOperations<N>,
    HasOperand {

    override fun Inc(): N = type(operation(IncArithmeticOperationInstruction))

    override fun Dec(): N = type(operation(DecArithmeticOperationInstruction))

    override fun UnaryPlus(): N = type(operand)

    override fun UnaryMinus(): N = type(operation(NegArithmeticOperationInstruction))

    override fun LessThan(other: NumberReference<*>) =
        BuiltinType.Boolean(operation(other, LtComparisonOperationInstruction))

    override fun LessThanOrEqual(other: NumberReference<*>) =
        BuiltinType.Boolean(operation(other, LteComparisonOperationInstruction))

    override fun GreaterThan(other: NumberReference<*>) =
        BuiltinType.Boolean(operation(other, GtComparisonOperationInstruction))

    override fun GreaterThanOrEqual(other: NumberReference<*>) =
        BuiltinType.Boolean(operation(other, GteComparisonOperationInstruction))

    override fun ToInt(): IntReference =
        BuiltinType.Int(operation(IntConversionInstruction))

    override fun ToLong(): LongReference =
        BuiltinType.Long(operation(LongConversionInstruction))

    override fun ToFloat(): FloatReference =
        BuiltinType.Float(operation(FloatConversionInstruction))

    override fun ToDouble(): DoubleReference =
        BuiltinType.Double(operation(DoubleConversionInstruction))
}