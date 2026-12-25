/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.reference.capability

import remex.client.compiler.block.HasOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.DoubleConversionInstruction
import remex.internal.instruction.FloatConversionInstruction
import remex.internal.instruction.GtComparisonOperationInstruction
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.IntConversionInstruction
import remex.internal.instruction.LongConversionInstruction
import remex.internal.instruction.LtComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.internal.instruction.NegArithmeticOperationInstruction
import remex.internal.instruction.UnaryOperationInstruction
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.NumberReference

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