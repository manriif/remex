package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.AbortRuntimeInstruction

internal interface RuntimePendingInstruction : PendingInstruction {

    data object Abort : RuntimePendingInstruction {

        override fun BlockMarkerResolver.resolve() = AbortRuntimeInstruction
    }
}