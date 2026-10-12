package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.Label
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.ToJumpInstruction
import kotlin.jvm.JvmInline

internal interface JumpPendingInstruction : PendingInstruction {

    @JvmInline
    value class To(private val handle: Label) : JumpPendingInstruction {

        override fun BlockMarkerResolver.resolve() = ToJumpInstruction(handle.index)
    }

    class IfFalse(private val handle: Label) : JumpPendingInstruction {

        override fun BlockMarkerResolver.resolve() = IfFalseJumpInstruction(handle.index)
    }

    @JvmInline
    value class IfTrue(private val handle: Label) : JumpPendingInstruction {

        override fun BlockMarkerResolver.resolve() = IfTrueJumpInstruction(handle.index)
    }

    @JvmInline
    value class IfNull(private val handle: Label) : JumpPendingInstruction {

        override fun BlockMarkerResolver.resolve() = IfNullJumpInstruction(handle.index)
    }

    @JvmInline
    value class IfNotNull(private val handle: Label) : JumpPendingInstruction {

        override fun BlockMarkerResolver.resolve() = IfNotNullJumpInstruction(handle.index)
    }
}