package remex.internal.instruction

import remex.internal.bytecode.Symbols

/**
 * The instructions that close resources.
 */
public sealed class ResourceInstruction : Instruction()

/**
 * Pops a resource handle and closes the resource. Remex no longer keeps it.
 */
public data object CloseResourceInstruction : ResourceInstruction() {

    override val instructionId: InstructionId
        get() = ResourceClose

    override fun toString(symbols: Symbols?): String =
        format("Close the resource")
}
