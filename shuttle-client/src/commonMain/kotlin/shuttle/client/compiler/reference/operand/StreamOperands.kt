package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.Task
import shuttle.client.compiler.variable.LocalVariable
import shuttle.internal.instruction.ImportNestedStreamInstruction
import shuttle.internal.instruction.PullStreamInstruction

// What pushes the handle of an element, read field by field: the current element of a flow loop,
// or an element of a list.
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
