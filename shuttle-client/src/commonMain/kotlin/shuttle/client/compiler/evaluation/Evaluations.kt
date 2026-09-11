package shuttle.client.compiler.evaluation

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.evaluation.EvaluationBase.Companion.impl
import shuttle.client.compiler.instructions.BitwiseInstructionResolver
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.primitives.BitwiseOperation
import shuttle.client.compiler.references.ReadableVariable

internal sealed interface EvaluationBase : Evaluation {

    fun addLoadInstruction(block: Block)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val Evaluation.impl: EvaluationBase
            get() = when (this) {
                is EvaluationBase -> this
            }
    }
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal abstract class DefaultEvaluation : EvaluationBase {

    override fun not(): Evaluation = NegatedEvaluation(this)

    override fun and(other: Evaluation): Evaluation =
        BitwiseEvaluation(this, other, BitwiseOperation.And)

    override fun or(other: Evaluation): Evaluation =
        BitwiseEvaluation(this, other, BitwiseOperation.Or)
}

internal class BooleanEvaluation(private val variable: ReadableVariable<Boolean>) :
    DefaultEvaluation(),
    PrimitiveEvaluation {

    override fun addLoadInstruction(block: Block) {
        block.addInstruction(VariableInstructionResolver.Load(variable))
    }
}

internal class BitwiseEvaluation(
    private val lhs: Evaluation,
    private val rhs: Evaluation,
    private val operation: BitwiseOperation.Logical
) : DefaultEvaluation() {

    override fun addLoadInstruction(block: Block) {
        lhs.impl.addLoadInstruction(block)
        rhs.impl.addLoadInstruction(block)
        block.addInstruction(BitwiseInstructionResolver(operation))
    }
}

internal class NegatedEvaluation(private val evaluation: EvaluationBase) : DefaultEvaluation() {

    override fun addLoadInstruction(block: Block) {
        evaluation.addLoadInstruction(block)
        block.addInstruction(BitwiseInstructionResolver(Not))
    }
}