package shuttle.client.compiler.enumeration

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.operation.ContainsComparisonSource

internal interface RangeInternal<T> : Range<T>

internal class RangeInternalImpl<T : StackValueSource.Owner>(
    private val start: T,
    private val endInclusive: T
) : RangeInternal<T> {

    override fun Contains(other: T): BooleanReference =
        BooleanReference(ContainsComparisonSource(start.source, endInclusive.source, other.source))
}