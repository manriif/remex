package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.CallBuiltinInstruction
import shuttle.instruction.CallProxyInstruction

internal class CallInstructionResolver(
    private val identifier: Short,
    private val isBuiltin: Boolean
) : InstructionResolver {

    override fun BlockMarkerResolver.resolve() = if (isBuiltin) {
        CallBuiltinInstruction(identifier)
    } else {
        CallProxyInstruction(identifier)
    }
}