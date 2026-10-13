package shuttle.client.compiler.operation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.instruction.OperationPendingInstruction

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

        val operation = if (endExclusive) {
            Operation.Comparison.ContainsUntil
        } else {
            Operation.Comparison.Contains
        }

        block.addInstruction(OperationPendingInstruction(operation))
    }
}

private class UnaryOperationOperand(
    private val self: Operand,
    private val operation: Operation.Unary
) : Operand {

    override fun emit(block: Block<*>) {
        self.emit(block)
        block.addInstruction(OperationPendingInstruction(operation))
    }
}

private class BinaryOperationOperand(
    private val lhs: Operand,
    private val rhs: Operand,
    private val operation: Operation.Binary
) : Operand {

    override fun emit(block: Block<*>) {
        lhs.emit(block)
        rhs.emit(block)
        block.addInstruction(OperationPendingInstruction(operation))
    }
}

///////////////////////////////////////////////////////////////////////////
// Factories
///////////////////////////////////////////////////////////////////////////

internal fun HasOperand.operate(
    other: HasOperand,
    operation: Operation.Binary
): Operand = BinaryOperationOperand(operand, other.operand, operation)

internal fun HasOperand.operate(
    operation: Operation.Unary
) : Operand = UnaryOperationOperand(operand, operation)