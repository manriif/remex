package remex.client.compiler.range

import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.ContainsComparisonOperand
import remex.client.dsl.range.Range
import remex.reference.BooleanReference
import remex.reference.Reference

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