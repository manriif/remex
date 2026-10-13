package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.instruction.DropStackInstruction

internal interface StackPendingInstruction : PendingInstruction {

    data object Drop : StackPendingInstruction {

        override fun BlockLabelResolver.resolve() = DropStackInstruction
    }
}