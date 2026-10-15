package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.instruction.ImportNestedStreamInstruction
import shuttle.instruction.PullStreamInstruction

internal class StreamIteration(
    val collection: LocalVariable<Int>,
    val element: LocalVariable<Int>
) {

    var active = true

    // Pushes the collection id, then the element index.
    fun emitPosition(block: Block<*>) {
        check(active) {
            "A flow element was used outside its loop"
        }

        collection.emit(block)
        element.emit(block)
    }
}

internal class StreamPullOperand(
    private val iteration: StreamIteration,
    private val field: Short // Local index for imported flows, leaf position for exported flows.
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitPosition(block)
        block.addInstruction(PullStreamInstruction(field))
    }
}

internal class ImportNestedStreamOperand(
    private val iteration: StreamIteration,
    private val stream: Short
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitPosition(block)
        block.addInstruction(ImportNestedStreamInstruction(stream))
    }
}
