package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.DropStackInstruction

internal interface StackInstructionResolver : InstructionResolver {

    data object Drop : StackInstructionResolver {

        override fun BlockMarkerResolver.resolve() = DropStackInstruction
    }
}