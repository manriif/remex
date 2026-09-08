package shuttle.client.compiler.instructions

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.Instruction

internal interface InstructionResolver {

    fun BlockMarkerResolver.resolve(): Instruction
}