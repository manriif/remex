package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.BuiltinType
import shuttle.internal.instruction.DecArithmeticOperationInstruction
import shuttle.internal.instruction.DoubleConversionInstruction
import shuttle.internal.instruction.FloatConversionInstruction
import shuttle.internal.instruction.GtComparisonOperationInstruction
import shuttle.internal.instruction.GteComparisonOperationInstruction
import shuttle.internal.instruction.IncArithmeticOperationInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IntConversionInstruction
import shuttle.internal.instruction.LongConversionInstruction
import shuttle.internal.instruction.LtComparisonOperationInstruction
import shuttle.internal.instruction.LteComparisonOperationInstruction
import shuttle.internal.instruction.NegArithmeticOperationInstruction
import shuttle.internal.instruction.UnaryOperationInstruction
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.NumberReference

internal class NumericImpl<N: NumberReference<N>>(
    private val type: BuiltinType<*, N>,
    override val operand: Operand
) : Numeric<N>,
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

    override fun ToInt(): IntReference = converted(BuiltinType.Int, IntConversionInstruction)

    override fun ToLong(): LongReference = converted(BuiltinType.Long, LongConversionInstruction)

    override fun ToFloat(): FloatReference =
        converted(BuiltinType.Float, FloatConversionInstruction)

    override fun ToDouble(): DoubleReference =
        converted(BuiltinType.Double, DoubleConversionInstruction)

    // A number of the target type is already converted.
    private fun <R : NumberReference<R>, I> converted(
        target: BuiltinType<*, R>,
        instruction: I
    ): R where I : Instruction, I : UnaryOperationInstruction =
        target(if (type == target) operand else operation(instruction))
}