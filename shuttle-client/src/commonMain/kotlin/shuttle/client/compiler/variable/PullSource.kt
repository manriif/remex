package shuttle.client.compiler.variable

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import shuttle.value.ValueType

internal class PullSource<Input, T>(
    private val pullMap: PullMap<Input>,
    private val resolver: PullResolver<Input, T>,
    private val type: ValueType<T>,
    private val name: String
) : StackValueSource {

    override fun push(block: Block) {
        val variable = pullMap.createVariable(block, name, type, resolver)
        block.addInstruction(VariableInstructionResolver.Pull(variable))
        variable.push(block)
    }
}