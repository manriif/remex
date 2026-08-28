package shuttle.client.compiler

import shuttle.client.compiler.instruction.InstructionMarker
import shuttle.client.compiler.instruction.InstructionResolver

internal interface Block {

    fun <R> block(
        marker: InstructionMarker,
        block: Block.() -> R
    ): R

    fun addInstruction(provider: InstructionResolver)
}