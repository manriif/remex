package shuttle.client.compiler.range

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.compiler.reference.operand.ContainsComparisonOperand
import shuttle.client.dsl.range.Range
import shuttle.reference.BooleanReference
import shuttle.reference.Reference

internal class RangeImpl<T : Reference>(
    private val start: T,
    private val end: T,
    private val endExclusive: Boolean = false
) : Range<T> {

    override fun Contains(other: T): BooleanReference = BuiltinType.Boolean(
        ContainsComparisonOperand(
            start = start.referenceImpl.operand,
            end = end.referenceImpl.operand,
            value = other.referenceImpl.operand,
            endExclusive = endExclusive
        )
    )
}