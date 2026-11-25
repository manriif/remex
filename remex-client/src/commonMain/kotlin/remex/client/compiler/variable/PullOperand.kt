package remex.client.compiler.variable

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.internal.instruction.LocalPullVariableInstruction

internal class PullOperand(private val variable: LocalVariable<*>) : Operand {

    override fun emit(block: Block<*>) {
        block.addInstruction(LocalPullVariableInstruction(variable.index))
    }
}