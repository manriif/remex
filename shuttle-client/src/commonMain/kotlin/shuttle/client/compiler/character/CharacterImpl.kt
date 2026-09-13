package shuttle.client.compiler.character

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.character.CharacterInternal.Companion.impl
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.TwoPopComparisonEvaluation
import shuttle.client.compiler.numeric.Int32
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.SelfConversionSource
import shuttle.client.compiler.operation.SelfOperationSource
import shuttle.client.compiler.operation.TwoPopOperationSource

internal interface CharacterInternal : Character, StackValueSource {

    companion object {

        val Character.impl: CharacterInternal
            get() = when (this) {
                is CharacterInternal -> this
            }
    }
}

internal class CharacterImpl(source: StackValueSource) :
    CharacterInternal,
    StackValueSource by source {

    // TODO: interpreter should return the char code
    override val code: Int32 by lazy { Int32(SelfConversionSource(this, ToInt)) }

    override fun Inc(): Character = Character(SelfOperationSource(this, Operation.Arithmetic.Inc))

    override fun Dec(): Character = Character(SelfOperationSource(this, Operation.Arithmetic.Dec))

    override fun Plus(other: Int32): Int32 =
        Int32(TwoPopOperationSource(this, other.impl, Operation.Arithmetic.Add))

    override fun Minus(other: Character): Int32 =
        Int32(TwoPopOperationSource(this, other.impl, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Character =
        Character(TwoPopOperationSource(this, other.impl, Operation.Arithmetic.Add))

    override fun Equals(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Eq)

    override fun NotEquals(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Neq)

    override fun LessThan(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Lt)

    override fun LessThanOrEqual(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Lte)

    override fun GreaterThan(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Gt)

    override fun GreaterThanOrEqual(other: Character): Evaluation =
        TwoPopComparisonEvaluation(this, other.impl, Operation.Comparison.Gte)
}

internal fun Character(source: StackValueSource): Character = CharacterImpl(source)