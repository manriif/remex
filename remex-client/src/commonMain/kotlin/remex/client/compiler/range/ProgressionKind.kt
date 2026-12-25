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
package remex.client.compiler.range

import remex.internal.instruction.AddArithmeticOperationInstruction
import remex.internal.instruction.ArithmeticOperationInstruction
import remex.internal.instruction.DecArithmeticOperationInstruction
import remex.internal.instruction.IncArithmeticOperationInstruction
import remex.internal.instruction.OperationInstruction
import remex.internal.instruction.ProgressionDownToOperationInstruction
import remex.internal.instruction.ProgressionOperationInstruction
import remex.internal.instruction.ProgressionUntilOperationInstruction
import remex.internal.instruction.SubArithmeticOperationInstruction

/**
 * How a progression computes its last value, then steps by its step or by one.
 */
internal enum class ProgressionKind(
    val operation: OperationInstruction,
    val stepOperation: ArithmeticOperationInstruction,
    val unitStepOperation: ArithmeticOperationInstruction
) {
    To(
        ProgressionOperationInstruction,
        AddArithmeticOperationInstruction,
        IncArithmeticOperationInstruction
    ),

    Until(
        ProgressionUntilOperationInstruction,
        AddArithmeticOperationInstruction,
        IncArithmeticOperationInstruction
    ),

    DownTo(
        ProgressionDownToOperationInstruction,
        SubArithmeticOperationInstruction,
        DecArithmeticOperationInstruction
    )
}