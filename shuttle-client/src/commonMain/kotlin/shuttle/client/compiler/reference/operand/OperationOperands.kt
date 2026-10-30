package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand
import shuttle.instruction.BinaryOperationInstruction
import shuttle.instruction.ContainsComparisonOperationInstruction
import shuttle.instruction.ContainsUntilComparisonOperationInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.UnaryOperationInstruction

internal class ContainsComparisonOperand(
    private val start: Operand,
    private val end: Operand,
    private val value: Operand,
    private val endExclusive: Boolean
) : Operand {

    override fun emit(block: Block<*>) {
        start.emit(block)
        end.emit(block)
        value.emit(block)

        block.addInstruction(
            if (endExclusive) {
                ContainsUntilComparisonOperationInstruction
            } else {
                ContainsComparisonOperationInstruction
            }
        )
    }
}

internal class UnaryOperationOperand<I>(
    private val self: Operand,
    private val instruction: I
) : Operand where I : Instruction, I : UnaryOperationInstruction {

    override fun emit(block: Block<*>) {
        self.emit(block)
        block.addInstruction(instruction)
    }
}

private class BinaryOperationOperand(
    private val lhs: Operand,
    private val rhs: Operand,
    private val instruction: Instruction
) : Operand {

    override fun emit(block: Block<*>) {
        lhs.emit(block)
        rhs.emit(block)
        block.addInstruction(instruction)
    }
}

///////////////////////////////////////////////////////////////////////////
// Factories
///////////////////////////////////////////////////////////////////////////

// The bounds keep the arity of the instruction right.
internal fun <I> HasOperand.operation(
    other: HasOperand,
    instruction: I
): Operand where I : Instruction, I : BinaryOperationInstruction =
    BinaryOperationOperand(operand, other.operand, instruction)

internal fun <I> HasOperand.operation(
    instruction: I
): Operand where I : Instruction, I : UnaryOperationInstruction =
    UnaryOperationOperand(operand, instruction)
