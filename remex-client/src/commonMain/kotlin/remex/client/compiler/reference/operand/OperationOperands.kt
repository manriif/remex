package remex.client.compiler.reference.operand

import remex.client.compiler.block.Block
import remex.client.compiler.block.HasOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralOperand
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.internal.instruction.BinaryOperationInstruction
import remex.internal.instruction.ContainsComparisonOperationInstruction
import remex.internal.instruction.ContainsUntilComparisonOperationInstruction
import remex.internal.instruction.IfFalseJumpInstruction
import remex.internal.instruction.IfTrueJumpInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.ToJumpInstruction
import remex.internal.instruction.UnaryOperationInstruction
import remex.internal.value.Value
import remex.reference.Reference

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

/**
 * Like Kotlin's `&&` and `||`, [right] runs only when [left] does not decide. [left] decides when
 * it equals [decisive], which is then the value of the whole.
 */
internal class ShortCircuitOperand(
    private val left: Operand,
    private val right: Operand,
    private val decisive: Boolean
) : Operand {

    override fun emit(block: Block<*>) {
        val decided = block.label("short_circuit")
        val end = block.label("short_circuit_end")

        left.emit(block)

        block.addInstruction {
            if (decisive) {
                IfTrueJumpInstruction(decided.index)
            } else {
                IfFalseJumpInstruction(decided.index)
            }
        }

        right.emit(block)
        block.addInstruction { ToJumpInstruction(end.index) }

        decided.place()
        LiteralOperand(Value.OfBoolean(decisive)).emit(block)
        end.place()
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

/**
 * The bounds keep the arity of the instruction right.
 */
internal fun <I> HasOperand.operation(
    other: Reference,
    instruction: I
): Operand where I : Instruction, I : BinaryOperationInstruction =
    operation(other.referenceImpl.operand, instruction)

internal fun <I> HasOperand.operation(
    other: Operand,
    instruction: I
): Operand where I : Instruction, I : BinaryOperationInstruction =
    BinaryOperationOperand(operand, other, instruction)

internal fun <I> HasOperand.operation(
    instruction: I
): Operand where I : Instruction, I : UnaryOperationInstruction =
    UnaryOperationOperand(operand, instruction)
