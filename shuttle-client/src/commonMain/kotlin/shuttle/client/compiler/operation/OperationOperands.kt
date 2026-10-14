package shuttle.client.compiler.operation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.block.Operand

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
                Operation.Comparison.ContainsUntil
            } else {
                Operation.Comparison.Contains
            }
        )
    }
}

private class UnaryOperationOperand(
    private val self: Operand,
    private val operation: Operation.Unary
) : Operand {

    override fun emit(block: Block<*>) {
        self.emit(block)
        block.addInstruction(operation)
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
        block.addInstruction(operation)
    }
}

///////////////////////////////////////////////////////////////////////////
// Factories
///////////////////////////////////////////////////////////////////////////

internal fun HasOperand.operation(
    other: HasOperand,
    operation: Operation.Binary
): Operand = BinaryOperationOperand(operand, other.operand, operation)

internal fun HasOperand.operation(
    operation: Operation.Unary
): Operand = UnaryOperationOperand(operand, operation)