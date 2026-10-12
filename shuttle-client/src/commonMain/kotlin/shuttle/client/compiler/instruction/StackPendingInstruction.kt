package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.DropStackInstruction

internal interface StackPendingInstruction : PendingInstruction {

    data object Drop : StackPendingInstruction {

        override fun BlockMarkerResolver.resolve() = DropStackInstruction
    }
}