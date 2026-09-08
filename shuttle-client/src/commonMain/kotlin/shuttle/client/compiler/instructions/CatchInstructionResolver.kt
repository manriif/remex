package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.Instruction
import kotlin.jvm.JvmInline

internal interface CatchInstructionResolver : InstructionResolver {

    @JvmInline
    value class Jump(private val marker: BlockMarker): CatchInstructionResolver {

        override fun BlockMarkerResolver.resolve(): Instruction {
            TODO("Not yet implemented")
        }
    }
}