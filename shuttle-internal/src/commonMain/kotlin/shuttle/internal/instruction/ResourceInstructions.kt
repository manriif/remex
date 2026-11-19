package shuttle.internal.instruction

import shuttle.internal.bytecode.Symbols

public sealed class ResourceInstruction : Instruction()

/**
 * Pops a resource handle and closes the resource. Shuttle no longer keeps it.
 */
public data object CloseResourceInstruction : ResourceInstruction() {

    override val instructionId: InstructionId
        get() = ResourceClose

    override fun toString(symbols: Symbols?): String =
        format("Close the resource")
}
