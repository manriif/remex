package remex.internal.instruction

import remex.internal.bytecode.Symbols

public sealed class LiteralInstruction : Instruction()

/**
 * Pushes null.
 */
public data object NullLiteralInstruction : LiteralInstruction() {

    override val instructionId: InstructionId
        get() = PushNull

    override fun toString(symbols: Symbols?): String =
        format("Push null")
}
