package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.instruction.VariablePendingInstruction

internal class PullOperand(private val variable: UninitializedVariable<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(VariablePendingInstruction.Pull(variable))
        variable.emit(block)
    }
}