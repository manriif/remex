package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.range.DoubleReferenceRangeImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.range.DoubleReferenceRange
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.reference.DoubleReference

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
