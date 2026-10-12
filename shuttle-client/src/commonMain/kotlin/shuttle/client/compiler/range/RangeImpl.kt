package shuttle.client.compiler.range

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.operation.ContainsComparisonOperand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.range.Range
import shuttle.client.dsl.reference.BooleanReference

internal class RangeImpl<T : HasOperand>(
    private val start: T,
    private val endInclusive: T
) : Range<T> {

    override fun Contains(other: T): BooleanReference = PrimitiveType.boolean(
        ContainsComparisonOperand(
            start = start.operand,
            endInclusive = endInclusive.operand,
            value = other.operand
        )
    )
}