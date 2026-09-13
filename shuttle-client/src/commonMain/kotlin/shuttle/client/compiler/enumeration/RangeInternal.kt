package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.ContainsComparisonEvaluation
import shuttle.client.compiler.evaluation.Evaluation

internal interface RangeInternal<T> : Range<T>

internal class RangeInternalImpl<T : StackValueSource>(
    private val start: StackValueSource,
    private val endInclusive: StackValueSource
) : RangeInternal<T> {

    override fun Contains(other: T): Evaluation =
        ContainsComparisonEvaluation(start, endInclusive, other)
}