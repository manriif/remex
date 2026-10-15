package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.LocalVariable
import shuttle.instruction.OpenNestedStreamInstruction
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
    private val field: LocalVariable<*>
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitPosition(block)
        block.addInstruction(PullStreamInstruction(field.index))
    }
}

internal class OpenNestedStreamOperand(
    private val iteration: StreamIteration,
    private val stream: Short
) : Operand {

    override fun emit(block: Block<*>) {
        iteration.emitPosition(block)
        block.addInstruction(OpenNestedStreamInstruction(stream))
    }
}
