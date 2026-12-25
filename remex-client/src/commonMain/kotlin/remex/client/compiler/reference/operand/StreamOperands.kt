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
import remex.client.compiler.block.Task
import remex.client.compiler.variable.LocalVariable
import remex.internal.instruction.ImportNestedStreamInstruction
import remex.internal.instruction.PullStreamInstruction

/**
 * What pushes the handle of an element, read field by field: the current element of a flow loop,
 * or an element of a list.
 */
internal fun interface ElementHandle {

    fun emitElement(block: Block<*>)
}

internal class StreamIteration(
    private val task: Task,
    val element: LocalVariable<Int>
) : ElementHandle {

    var active = true

    // Pushes the handle of the current element.
    override fun emitElement(block: Block<*>) {
        check(active) {
            "A flow element was used outside its loop"
        }

        // The loop moves on while a task runs, so a task cannot read the current element.
        check(task === block.task) {
            "A flow element cannot be used inside a Launch or Async body. Store its fields in " +
                    "vals before launching."
        }

        element.emit(block)
    }
}

internal class StreamPullOperand(
    private val iteration: ElementHandle,
    private val field: Short // Position of the field in its element.
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitElement(block)
        block.addInstruction(PullStreamInstruction(field))
    }
}

internal class ImportNestedStreamOperand(
    private val iteration: ElementHandle,
    private val stream: Short
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitElement(block)
        block.addInstruction(ImportNestedStreamInstruction(stream))
    }
}
