package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.OperationInstructionResolver
import shuttle.client.compiler.operation.Operation

internal sealed interface EvaluationInternal : Evaluation, StackValueSource {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val Evaluation.impl: EvaluationInternal
            get() = when (this) {
                is EvaluationInternal -> this
            }
    }
}

internal abstract class DefaultEvaluation : EvaluationInternal {

    override fun And(other: Evaluation) =
        TwoPopLogicalEvaluation(this, other, Operation.Logical.And)

    override fun Or(other: Evaluation) =
        TwoPopLogicalEvaluation(this, other, Operation.Logical.Or)

    override fun Not(): Evaluation = NotEvaluation(this)
}

///////////////////////////////////////////////////////////////////////////
// Logical
///////////////////////////////////////////////////////////////////////////

internal class RootEvaluation(source: StackValueSource) :
    DefaultEvaluation(),
    PrimitiveEvaluation,
    StackValueSource by source

internal class TwoPopLogicalEvaluation(
    private val lhs: Evaluation,
    private val rhs: Evaluation,
    private val operation: Operation.Logical.AndOr
) : DefaultEvaluation() {

    override fun push(block: Block) {
        lhs.impl.push(block)
        rhs.impl.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class NotEvaluation(private val evaluation: EvaluationInternal) : DefaultEvaluation() {

    override fun push(block: Block) {
        evaluation.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Logical.Not))
    }
}

///////////////////////////////////////////////////////////////////////////
// Comparison
///////////////////////////////////////////////////////////////////////////

internal class TwoPopComparisonEvaluation(
    private val lhs: StackValueSource,
    private val rhs: StackValueSource,
    private val operation: Operation.Comparison.TwoPop
) : DefaultEvaluation() {

    override fun push(block: Block) {
        lhs.push(block)
        rhs.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class ContainsComparisonEvaluation(
    private val start: StackValueSource,
    private val endInclusive: StackValueSource,
    private val value: StackValueSource
) : DefaultEvaluation() {

    override fun push(block: Block) {
        start.push(block)
        endInclusive.push(block)
        value.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Comparison.Contains))
    }
}