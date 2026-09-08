package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.CallBuiltin
import shuttle.instruction.CallProxy

internal class CallInstructionResolver(
    private val identifier: Short,
    private val isBuiltin: Boolean
) : InstructionResolver {

    override fun BlockMarkerResolver.resolve() = if (isBuiltin) {
        CallBuiltin(identifier)
    } else {
        CallProxy(identifier)
    }
}