package shuttle.instruction

import shuttle.bytecode.Symbols

public sealed class StackInstruction: Instruction()

/**
 * Pops the top value.
 */
public data object DropStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Drop

    override fun toString(symbols: Symbols?): String =
        format("Discard the value")

    internal object Codec : SelfInstructionCodec<DropStackInstruction>(DropStackInstruction)
}

/**
 * Pushes a copy of the top value.
 */
public data object DupStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Dup

    override fun toString(symbols: Symbols?): String =
        format("Duplicate the value")

    internal object Codec : SelfInstructionCodec<DupStackInstruction>(DupStackInstruction)
}