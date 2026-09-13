package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.instructions.OperationInstructionResolver
import shuttle.client.compiler.operations.Operation

internal sealed interface EvaluationInternal : Evaluation, StackValue {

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

internal class RootEvaluation(stackValue: StackValue) :
    DefaultEvaluation(),
    PrimitiveEvaluation,
    StackValue by stackValue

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
    private val lhs: StackValue,
    private val rhs: StackValue,
    private val operation: Operation.Comparison.TwoPop
) : DefaultEvaluation() {

    override fun push(block: Block) {
        lhs.push(block)
        rhs.push(block)
        block.addInstruction(OperationInstructionResolver(operation))
    }
}

internal class ContainsComparisonEvaluation(
    private val start: StackValue,
    private val endInclusive: StackValue,
    private val value: StackValue
) : DefaultEvaluation() {

    override fun push(block: Block) {
        start.push(block)
        endInclusive.push(block)
        value.push(block)
        block.addInstruction(OperationInstructionResolver(Operation.Comparison.Contains))
    }
}