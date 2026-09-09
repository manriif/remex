package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker

internal abstract class EvaluationImpl : Evaluation {

    override fun not(): Evaluation = NegatedEvaluation(this)

    override fun and(other: Evaluation): Evaluation =
        OperatorEvaluation(this, other, EvaluationOperator.And)

    override fun or(other: Evaluation): Evaluation =
        OperatorEvaluation(this, other, EvaluationOperator.Or)

    abstract fun handleJumping(block: Block, marker: BlockMarker)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val Evaluation.impl: EvaluationImpl
            get() = when (this) {
                is EvaluationImpl -> this
            }
    }
}

internal class SingleEvaluation : EvaluationImpl() {

    override fun handleJumping(block: Block, marker: BlockMarker) {
        TODO("Not yet implemented")
    }
}

internal class NegatedEvaluation(evaluation: Evaluation): EvaluationImpl() {

    override fun handleJumping(block: Block, marker: BlockMarker) {
        TODO("Not yet implemented")
    }
}

internal class OperatorEvaluation(
    private val lhs: Evaluation,
    private val rhs: Evaluation,
    private val operator: EvaluationOperator
) : EvaluationImpl() {

    override fun handleJumping(block: Block, marker: BlockMarker) {
        TODO("Not yet implemented")
    }
}