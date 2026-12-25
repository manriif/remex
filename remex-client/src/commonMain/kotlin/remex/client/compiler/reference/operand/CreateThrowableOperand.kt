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
package remex.client.compiler.reference.operand

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.leavesOf
import remex.client.fault.CatchableImpl
import remex.internal.instruction.CreateExceptionInstruction
import remex.internal.instruction.NullLiteralInstruction

/**
 * Creates a new throwable each time it is emitted, like a constructor call.
 */
internal class CreateThrowableOperand<T>(
    private val catchable: CatchableImpl.Concrete<*, T>,
    private val data: T,
    private val cause: Operand?
) : Operand {

    override fun emit(block: Block<*>) {
        when (cause) {
            null -> block.addInstruction(NullLiteralInstruction)
            else -> cause.emit(block)
        }

        leavesOf(data, catchable.adapter).asReversed().forEach { leaf ->
            leaf.operand.emit(block)
        }

        block.addInstruction(CreateExceptionInstruction(catchable.namespace, catchable.identifier))
    }
}
