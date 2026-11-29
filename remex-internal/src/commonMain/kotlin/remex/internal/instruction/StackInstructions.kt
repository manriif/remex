package remex.internal.instruction

import remex.internal.bytecode.Symbols

/**
 * The instructions that move values on the operand stack.
 */
public sealed class StackInstruction : Instruction()

/**
 * Pops the top value.
 */
public data object DropStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Drop

    override fun toString(symbols: Symbols?): String =
        format("Discard the value")
}

/**
 * Pushes a copy of the top value.
 */
public data object DupStackInstruction : StackInstruction() {

    override val instructionId: InstructionId
        get() = Dup

    override fun toString(symbols: Symbols?): String =
        format("Duplicate the value")
}