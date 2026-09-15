package shuttle.client.compiler.character

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.character.CharacterInternal.Companion.impl
import shuttle.client.compiler.conversion.ConversionSource
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.numeric.Int32
import shuttle.client.compiler.numeric.NumericInternal.Companion.impl
import shuttle.client.compiler.operation.OneSideOperationSource
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.TwoSideOperationSource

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

    override val code: Int32 by lazy { Int32(ConversionSource(this, ToInt)) }

    override fun Inc(): Character =
        Character(OneSideOperationSource(this, Operation.Arithmetic.Inc))

    override fun Dec(): Character =
        Character(OneSideOperationSource(this, Operation.Arithmetic.Dec))

    override fun Plus(other: Int32): Int32 =
        Int32(TwoSideOperationSource(this, other.impl, Operation.Arithmetic.Add))

    override fun Minus(other: Character): Int32 =
        Int32(TwoSideOperationSource(this, other.impl, Operation.Arithmetic.Sub))

    override fun Minus(other: Int32): Character =
        Character(TwoSideOperationSource(this, other.impl, Operation.Arithmetic.Add))

    override fun Equals(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Eq)

    override fun NotEquals(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Neq)

    override fun LessThan(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Lt)

    override fun LessThanOrEqual(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Lte)

    override fun GreaterThan(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Gt)

    override fun GreaterThanOrEqual(other: Character): Evaluation =
        TwoSideComparisonEvaluation(this, other.impl, Operation.Comparison.Gte)
}

internal fun Character(source: StackValueSource): Character = CharacterImpl(source)