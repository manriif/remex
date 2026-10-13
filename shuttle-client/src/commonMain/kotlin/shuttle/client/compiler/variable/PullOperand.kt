package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.instruction.UninitializedPullVariableInstruction

internal class PullOperand(private val variable: UninitializedVariable<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(UninitializedPullVariableInstruction(variable.index))
        variable.emit(block)
    }
}