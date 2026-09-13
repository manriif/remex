package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.Instruction

internal interface InstructionResolver {

    fun BlockMarkerResolver.resolve(): Instruction
}