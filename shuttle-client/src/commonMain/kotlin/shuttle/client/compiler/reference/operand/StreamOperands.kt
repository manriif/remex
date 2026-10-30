package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.Task
import shuttle.client.compiler.variable.LocalVariable
import shuttle.instruction.ImportNestedStreamInstruction
import shuttle.instruction.PullStreamInstruction

internal class StreamIteration(
    private val task: Task,
    val element: LocalVariable<Int>
) {

    var active = true

    // Pushes the handle of the current element.
    fun emitElement(block: Block<*>) {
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
    private val iteration: StreamIteration,
    private val field: Short // Position of the field in its element.
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitElement(block)
        block.addInstruction(PullStreamInstruction(field))
    }
}

internal class ImportNestedStreamOperand(
    private val iteration: StreamIteration,
    private val stream: Short
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitElement(block)
        block.addInstruction(ImportNestedStreamInstruction(stream))
    }
}
