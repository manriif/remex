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

import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.BinaryOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.SubArithmeticOperationInstruction
import remex.reference.BuiltinReference
import remex.reference.NumberReference

/**
 * An operation of two numbers. Like Kotlin's numeric promotion, its result is of the widest of
 * both types and Int, which the signature of each operation states. Adding or subtracting a
 * literal one to a number of the type of the result increments or decrements it.
 */
internal fun <R : BuiltinReference<R>, I> NumberReference<*>.arithmetic(
    other: NumberReference<*>,
    instruction: I,
    result: BuiltinType<*, R>
): R where I : Instruction, I : BinaryOperationInstruction {
    val receiver = referenceImpl
    val stepped = receiver.valueType == result.valueType && other.isLiteralOne()

    val operand = when {
        stepped && instruction == AddArithmeticOperationInstruction ->
            receiver.operation(IncArithmeticOperationInstruction)

        stepped && instruction == SubArithmeticOperationInstruction ->
            receiver.operation(DecArithmeticOperationInstruction)

        else -> receiver.operation(other, instruction)
    }

    return result(operand)
}

private fun NumberReference<*>.isLiteralOne(): Boolean {
    val literal = referenceImpl.operand as? LiteralOperand
    return (literal?.value?.value as? Number)?.toDouble() == 1.0
}
