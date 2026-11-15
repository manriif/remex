package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.range.FloatReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.range.FloatReferenceRange
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.reference.FloatReference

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
