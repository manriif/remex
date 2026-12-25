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
import remex.internal.instruction.AndBitwiseOperationInstruction
import remex.internal.instruction.NotBitwiseOperationInstruction
import remex.internal.instruction.OrBitwiseOperationInstruction
import remex.internal.instruction.ShlShiftBitwiseOperationInstruction
import remex.internal.instruction.ShrShiftBitwiseOperationInstruction
import remex.internal.instruction.UshrShiftBitwiseOperationInstruction
import remex.internal.instruction.XorBitwiseOperationInstruction
import remex.reference.BuiltinReference
import remex.reference.IntReference

/**
 * The bitwise operations of an Int or a Long, which give a value of its type.
 */
internal class BitwiseOperableImpl<N : BuiltinReference<N>>(
    private val type: BuiltinType<*, N>,
    override val operand: Operand
) : BitwiseOperable<N>,
    HasOperand {

    override fun And(other: N): N = type(operation(other, AndBitwiseOperationInstruction))

    override fun Or(other: N): N = type(operation(other, OrBitwiseOperationInstruction))

    override fun Xor(other: N): N = type(operation(other, XorBitwiseOperationInstruction))

    override fun Inv(): N = type(operation(NotBitwiseOperationInstruction))

    override fun Shl(bitCount: IntReference): N =
        type(operation(bitCount, ShlShiftBitwiseOperationInstruction))

    override fun Shr(bitCount: IntReference): N =
        type(operation(bitCount, ShrShiftBitwiseOperationInstruction))

    override fun Ushr(bitCount: IntReference): N =
        type(operation(bitCount, UshrShiftBitwiseOperationInstruction))
}
