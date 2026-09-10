package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.BlockMarker
import shuttle.client.compiler.instructions.JumpInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ReadableVariable

internal abstract class EvaluationImpl : Evaluation {

    override fun evaluate(): Evaluation = this

    override fun and(other: Evaluatable): Evaluatable =
        OperatorEvaluation(this, other, EvaluationOperator.And, false)

    override fun or(other: Evaluatable): Evaluatable =
        OperatorEvaluation(this, other, EvaluationOperator.Or, false)

    abstract fun load(block: Block)

    abstract fun loadAndJump(block: Block, marker: BlockMarker)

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

internal class BooleanEvaluation(
    private val variable: ReadableVariable<Boolean>,
    private val negate: Boolean
) : EvaluationImpl() {

    override fun not(): Evaluatable = BooleanEvaluation(variable, !negate)

    override fun load(block: Block) {
        block.addInstruction(VariableInstructionResolver.Load(variable))
    }

    override fun loadAndJump(block: Block, marker: BlockMarker) = block.run {
        load(block)

        if (negate) {
            addInstruction(JumpInstructionResolver.IfFalse(marker))
        } else {
            addInstruction(JumpInstructionResolver.IfTrue(marker))
        }
    }
}

internal class OperatorEvaluation(
    private val lhs: Evaluatable,
    private val rhs: Evaluatable,
    private val operator: EvaluationOperator,
    private val negate: Boolean
) : EvaluationImpl() {

    override fun not(): Evaluatable = OperatorEvaluation(lhs, rhs, operator, !negate)

    override fun load(block: Block) {
        lhs.evaluate().impl.load(block)
    }

    override fun loadAndJump(block: Block, marker: BlockMarker) {
        TODO("Not yet implemented")
    }
}