package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.range.DoubleReferenceRangeImpl
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.dsl.range.DoubleReferenceRange
import remex.client.compiler.reference.capability.Numeric
import remex.reference.DoubleReference

internal class DoubleReferenceImpl(operand: Operand) :
    DoubleReference,
    BuiltinReferenceInternal<DoubleReference> by BuiltinReferenceImpl(BuiltinType.Double, operand),
    Numeric<DoubleReference> by NumericImpl(BuiltinType.Double, operand) {

    fun RangeTo(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other)

    fun RangeUntil(other: DoubleReference): DoubleReferenceRange =
        DoubleReferenceRangeImpl(this, other, endExclusive = true)

    override fun toString(): String = referenceToString()
}

internal val DoubleReference.impl: DoubleReferenceImpl
    get() = resolved()
