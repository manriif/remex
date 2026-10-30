package shuttle.client.compiler.enumerable

import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.reference.operand.ContainsComparisonOperand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.enumerable.Range
import shuttle.client.dsl.reference.BooleanReference

internal class RangeImpl<T : HasOperand>(
    private val start: T,
    private val end: T,
    private val endExclusive: Boolean = false
) : Range<T> {

    override fun Contains(other: T): BooleanReference = BuiltinType.Boolean(
        ContainsComparisonOperand(
            start = start.operand,
            end = end.operand,
            value = other.operand,
            endExclusive = endExclusive
        )
    )
}