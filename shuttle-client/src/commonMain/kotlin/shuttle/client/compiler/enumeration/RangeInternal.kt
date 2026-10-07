package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.operation.ContainsComparisonSource

internal interface RangeInternal<T> : Range<T>

internal class RangeInternalImpl<T : StackValueSource.Owner>(
    private val start: StackValueSource,
    private val endInclusive: StackValueSource
) : RangeInternal<T> {

    override fun Contains(other: T): BooleanReference =
        BooleanReference(ContainsComparisonSource(start, endInclusive, other.source))
}