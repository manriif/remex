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
package remex.client.compiler.reference

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.dsl.reference.DeferredReference
import remex.client.dsl.reference.JobReference
import remex.internal.instruction.Instruction
import remex.internal.instruction.IsActiveTaskInstruction
import remex.internal.instruction.IsCancelledTaskInstruction
import remex.internal.instruction.IsCompletedTaskInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference

internal class JobReferenceImpl(override val operand: Operand) : JobReference() {

    override val valueType: ValueType<*>
        get() = ValueType.OfJob

    override fun withOperand(operand: Operand): JobReference = JobReferenceImpl(operand)

    override fun IsActive(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsActiveTaskInstruction))

    override fun IsCompleted(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCompletedTaskInstruction))

    override fun IsCancelled(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCancelledTaskInstruction))
}

internal class DeferredReferenceImpl<T>(
    override val operand: Operand,
    override val result: T?
) : DeferredReference<T>() {

    override val valueType: ValueType<*>
        get() = ValueType.OfDeferred

    override fun withOperand(operand: Operand): DeferredReference<T> =
        DeferredReferenceImpl(operand, result)

    override fun IsActive(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsActiveTaskInstruction))

    override fun IsCompleted(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCompletedTaskInstruction))

    override fun IsCancelled(): BooleanReference =
        BuiltinType.Boolean(TaskQueryOperand(operand, IsCancelledTaskInstruction))
}

private class TaskQueryOperand(
    private val handle: Operand,
    private val instruction: Instruction
) : Operand {

    override fun emit(block: Block<*>) {
        handle.emit(block)
        block.addInstruction(instruction)
    }
}
