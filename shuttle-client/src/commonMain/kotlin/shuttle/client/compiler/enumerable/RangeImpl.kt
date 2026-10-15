package shuttle.client.compiler.enumerable

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.operation.ContainsComparisonOperand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.enumerable.Range
import shuttle.client.dsl.reference.BooleanReference

internal class RangeImpl<T : HasOperand>(
    private val start: T,
    private val end: T,
    private val endExclusive: Boolean = false
) : Range<T> {

    override fun Contains(other: T): BooleanReference = PrimitiveType.boolean(
        ContainsComparisonOperand(
            start = start.operand,
            end = end.operand,
            value = other.operand,
            endExclusive = endExclusive
        )
    )
}