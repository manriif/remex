package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.BuiltinCallInstruction
import shuttle.instruction.ProxyCallInstruction

internal class CallInstructionResolver(
    private val identifier: Short,
    private val isBuiltin: Boolean
) : InstructionResolver {

    override fun BlockMarkerResolver.resolve() = if (isBuiltin) {
        BuiltinCallInstruction(identifier)
    } else {
        ProxyCallInstruction(identifier)
    }
}