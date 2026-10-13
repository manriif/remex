package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.instruction.AbortRuntimeInstruction

internal interface RuntimePendingInstruction : PendingInstruction {

    data object Abort : RuntimePendingInstruction {

        override fun BlockLabelResolver.resolve() = AbortRuntimeInstruction
    }
}