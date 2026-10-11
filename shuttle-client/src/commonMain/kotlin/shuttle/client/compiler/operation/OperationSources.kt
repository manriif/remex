package shuttle.client.compiler.operation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.OperationInstructionResolver

internal object IncrementOperationSource : StackValueSource {

    override fun push(block: Block<*>) {
        block.addInstruction(OperationInstructionResolver(Operation.Arithmetic.Inc))
    }
}

internal class ContainsComparisonSource(
    private val start: StackValueSource,
    private val endInclusive: StackValueSource,
    private val value: StackValueSource
) : StackValueSource {

    override fun push(block: Block<*>) {
        start.push(block)
        endInclusive.push(block)
        value.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Comparison.Contains))
    }
}

private class OneSideOperationSource(
    private val self: StackValueSource,
    private val operation: Operation.OneSide
) : StackValueSource {

    override fun push(block: Block<*>) {
        self.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

private class TwoSideOperationSource(
    private val lhs: StackValueSource,
    private val rhs: StackValueSource,
    private val operation: Operation.TwoSide
) : StackValueSource {

    override fun push(block: Block<*>) {
        lhs.push(block)
        rhs.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

///////////////////////////////////////////////////////////////////////////
// Factories
///////////////////////////////////////////////////////////////////////////

internal fun StackValueSource.Owner.operate(
    other: StackValueSource.Owner,
    operation: Operation.TwoSide
): StackValueSource = TwoSideOperationSource(source, other.source, operation)

internal fun StackValueSource.Owner.operate(
    operation: Operation.OneSide
) : StackValueSource = OneSideOperationSource(source, operation)