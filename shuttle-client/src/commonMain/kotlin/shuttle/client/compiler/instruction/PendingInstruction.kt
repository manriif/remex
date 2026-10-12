package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockMarkerResolver
import shuttle.instruction.Instruction

internal interface PendingInstruction {

    fun BlockMarkerResolver.resolve(): Instruction
}