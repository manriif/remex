package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.range.IntReferenceRangeImpl
import shuttle.client.compiler.reference.PrimitiveType.Companion.byte
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.NumberOperations

internal class ByteReferenceImpl(operand: Operand) :
    ByteReference(),
    PrimitiveReferenceInternal<Byte, ByteReference> by PrimitiveReferenceImpl(byte, operand),
    NumberOperations<ByteReference> by NumberOperationsImpl(byte, operand),
    IntPromoting by IntPromotingImpl(operand) {

    override fun UnaryPlus(): ByteReference = this

    override fun RangeTo(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(ToInt(), other)

    override fun RangeUntil(other: IntReference): IntReferenceRange =
        IntReferenceRangeImpl(ToInt(), other, endExclusive = true)
}