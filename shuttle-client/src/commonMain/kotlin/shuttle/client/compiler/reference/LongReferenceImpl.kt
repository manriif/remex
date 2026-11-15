package shuttle.client.compiler.reference

import shuttle.client.compiler.reference.capability.BitwiseOperable
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.range.LongReferenceRangeImpl
import shuttle.client.compiler.range.ProgressionImpl
import shuttle.client.compiler.range.ProgressionKind
import shuttle.client.compiler.reference.capability.IntegerNarrowableImpl
import shuttle.client.compiler.reference.capability.NumericImpl
import shuttle.client.dsl.range.LongReferenceRange
import shuttle.client.dsl.range.Progression
import shuttle.client.compiler.reference.capability.IntegerNarrowable
import shuttle.client.compiler.reference.capability.Numeric
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.client.compiler.reference.capability.BitwiseOperableImpl

internal class LongReferenceImpl(operand: Operand) :
    LongReference,
    BuiltinReferenceInternal<LongReference> by BuiltinReferenceImpl(BuiltinType.Long, operand),
    Numeric<LongReference> by NumericImpl(BuiltinType.Long, operand),
    BitwiseOperable<LongReference> by BitwiseOperableImpl(BuiltinType.Long, operand),
    IntegerNarrowable by IntegerNarrowableImpl(operand) {

    fun RangeTo(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other)

    fun RangeUntil(other: LongReference): LongReferenceRange =
        LongReferenceRangeImpl(this, other, endExclusive = true)

    fun DownTo(other: LongReference): Progression<LongReference, LongReference> =
        ProgressionImpl(this, other, LiteralScopeImpl.Literal(1L), ProgressionKind.DownTo)

    fun RangeTo(other: ByteReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: ByteReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: ByteReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    fun RangeTo(other: ShortReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: ShortReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: ShortReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    fun RangeTo(other: IntReference): LongReferenceRange =
        RangeTo(other.impl.ToLong())

    fun RangeUntil(other: IntReference): LongReferenceRange =
        RangeUntil(other.impl.ToLong())

    fun DownTo(other: IntReference): Progression<LongReference, LongReference> =
        DownTo(other.impl.ToLong())

    override fun toString(): String = referenceToString()
}

internal val LongReference.impl: LongReferenceImpl
    get() = resolved()
