package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.CallInstruction

internal class CallInstructionResolver(
    private val scope: Short,
    private val identifier: Short
) : InstructionResolver {

    override fun BlockMarkerResolver.resolve() = CallInstruction(scope, identifier)
}