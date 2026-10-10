package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver

internal class PullSource(private val variable: ImportedVariable<*>) : StackValueSource {

    override fun push(block: Block) {
        block.addInstruction(VariableInstructionResolver.Pull(variable))
        variable.push(block)
    }
}