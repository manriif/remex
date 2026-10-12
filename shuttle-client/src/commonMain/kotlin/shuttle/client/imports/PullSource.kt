package shuttle.client.imports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.variable.UninitializedVariable

internal class PullSource(private val variable: UninitializedVariable<*>) : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(VariableInstructionResolver.Pull(variable))
        variable.push(block)
    }
}