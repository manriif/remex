package remex.client.compiler.reference

import remex.client.compiler.reference.capability.BitwiseOperable
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.block.Operand
import remex.client.compiler.range.LongReferenceRangeImpl
import remex.client.compiler.range.ProgressionImpl
import remex.client.compiler.range.ProgressionKind
import remex.client.compiler.reference.capability.IntegerNarrowableImpl
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
import remex.client.compiler.reference.capability.IntegerNarrowable
import remex.client.compiler.reference.capability.Numeric
import remex.reference.ByteReference
import remex.reference.ShortReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.client.compiler.reference.capability.BitwiseOperableImpl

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
