package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.internal.instruction.LocalPullVariableInstruction

internal class PullOperand(private val variable: LocalVariable<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LocalPullVariableInstruction(variable.index))
        variable.emit(block)
    }
}