package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.StackValue
import shuttle.client.compiler.evaluation.ContainsComparisonEvaluation
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.numbers.NumericInternal.Companion.impl

public class NumericRangeImpl<N : Numeric<N>> internal constructor(
    private val start: StackValue,
    private val endInclusive: StackValue
) : NumericRange<N> {

    override fun Contains(other: N): Evaluation =
        ContainsComparisonEvaluation(start, endInclusive, other.impl)
}