package shuttle.client.compiler.enumerable

import shuttle.client.compiler.reference.operand.ContainsComparisonOperand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.enumerable.Range
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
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