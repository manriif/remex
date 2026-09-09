package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.JumpIfFalseInstruction
import shuttle.instruction.JumpIfTrueInstruction
import shuttle.instruction.JumpToInstruction
import kotlin.jvm.JvmInline

internal interface JumpInstructionResolver : InstructionResolver {

    @JvmInline
    value class To(private val handle: BlockMarker) : JumpInstructionResolver {

        override fun BlockMarkerResolver.resolve() = JumpToInstruction(handle.index)
    }

    @JvmInline
    value class IfFalse(private val handle: BlockMarker) : JumpInstructionResolver {

        override fun BlockMarkerResolver.resolve() = JumpIfFalseInstruction(handle.index)
    }

    @JvmInline
    value class IfTrue(private val handle: BlockMarker) : JumpInstructionResolver {

        override fun BlockMarkerResolver.resolve() = JumpIfTrueInstruction(handle.index)
    }
}