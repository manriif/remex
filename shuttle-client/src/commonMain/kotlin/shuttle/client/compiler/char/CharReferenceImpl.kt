package shuttle.client.compiler.char

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.convert
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.evaluation.TwoSideComparisonEvaluation
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operate
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.PrimitiveReferenceImpl

private class CharReferenceImpl(source: StackValueSource) :
    CharReference(),
    PrimitiveReference<CharReference> by PrimitiveReferenceImpl(source) {

    override val code: IntReference by lazy { IntReference(convert(ToInt)) }

    override fun Inc(): CharReference =
        CharReference(operate(Operation.Arithmetic.Inc))

    override fun Dec(): CharReference =
        CharReference(operate(Operation.Arithmetic.Dec))

    override fun Plus(other: IntReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Add))

    override fun Minus(other: CharReference): IntReference =
        IntReference(operate(other, Operation.Arithmetic.Sub))

    override fun Minus(other: IntReference): CharReference =
        CharReference(operate(other, Operation.Arithmetic.Add))

    override fun Equals(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Eq)

    override fun NotEquals(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Neq)

    override fun LessThan(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Lt)

    override fun LessThanOrEqual(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Lte)

    override fun GreaterThan(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Gt)

    override fun GreaterThanOrEqual(other: CharReference): BooleanReference =
        TwoSideComparisonEvaluation(source, other.source, Operation.Comparison.Gte)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal fun CharReference(source: StackValueSource): CharReference = CharReferenceImpl(source)