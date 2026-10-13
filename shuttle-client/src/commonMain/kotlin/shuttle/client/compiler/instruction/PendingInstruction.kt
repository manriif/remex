package shuttle.client.compiler.instruction

import shuttle.client.compiler.block.BlockLabelResolver
import shuttle.instruction.Instruction

internal interface PendingInstruction {

    fun BlockLabelResolver.resolve(): Instruction
}