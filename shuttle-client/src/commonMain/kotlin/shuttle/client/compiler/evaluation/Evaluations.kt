package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instruction.OperationInstructionResolver
import shuttle.client.compiler.operation.Operation

internal sealed interface EvaluationInternal : Evaluation, StackValueSource.Owner {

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

internal abstract class DefaultEvaluation : EvaluationInternal, StackValueSource {

    override val source: StackValueSource
        get() = this

    override fun And(other: Evaluation) =
        TwoSideLogicalEvaluation(this, other, Operation.Logical.And)

    override fun Or(other: Evaluation) =
        TwoSideLogicalEvaluation(this, other, Operation.Logical.Or)

    override fun Not(): Evaluation = NotLogicalEvaluation(this)
}

///////////////////////////////////////////////////////////////////////////
// Boolean
///////////////////////////////////////////////////////////////////////////

internal class BooleanInternalImpl(source: StackValueSource) :
    DefaultEvaluation(),
    StackValueSource by source

///////////////////////////////////////////////////////////////////////////
// Logical
///////////////////////////////////////////////////////////////////////////

internal class TwoSideLogicalEvaluation(
    private val lhs: Evaluation,
    private val rhs: Evaluation,
    private val operation: Operation.Logical.TwoSide
) : DefaultEvaluation() {

    override fun push(block: Block) {
        lhs.impl.source.push(block)
        rhs.impl.source.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class NotLogicalEvaluation(private val evaluation: EvaluationInternal) :
    DefaultEvaluation() {

    override fun push(block: Block) {
        evaluation.source.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Logical.Not))
    }
}

///////////////////////////////////////////////////////////////////////////
// Comparison
///////////////////////////////////////////////////////////////////////////

internal class TwoSideComparisonEvaluation(
    private val lhs: StackValueSource,
    private val rhs: StackValueSource,
    private val operation: Operation.Comparison.TwoSide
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
) : DefaultEvaluation(),
    StackValueSource {

    override fun push(block: Block) {
        start.push(block)
        endInclusive.push(block)
        value.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Comparison.Contains))
    }
}