package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.range.FloatReferenceRangeImpl
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.dsl.range.FloatReferenceRange
import remex.client.compiler.reference.capability.Numeric
import remex.reference.FloatReference

internal class FloatReferenceImpl(operand: Operand) :
    FloatReference,
    BuiltinReferenceInternal<FloatReference> by BuiltinReferenceImpl(BuiltinType.Float, operand),
    Numeric<FloatReference> by NumericImpl(BuiltinType.Float, operand) {

    fun RangeTo(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other)

    fun RangeUntil(other: FloatReference): FloatReferenceRange =
        FloatReferenceRangeImpl(this, other, endExclusive = true)

    override fun toString(): String = referenceToString()
}

internal val FloatReference.impl: FloatReferenceImpl
    get() = resolved()
