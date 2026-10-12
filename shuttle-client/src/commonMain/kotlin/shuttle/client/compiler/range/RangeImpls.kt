package shuttle.client.compiler.range

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.range.CharReferenceRange
import shuttle.client.dsl.range.DoubleReferenceRange
import shuttle.client.dsl.range.FloatReferenceRange
import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.LongReferenceRange
import shuttle.client.dsl.range.ProgressionInternal
import shuttle.client.dsl.range.Range
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference

internal class CharReferenceRangeImpl(
    start: CharReference,
    endInclusive: CharReference,
    step: IntReference = LiteralScopeImpl.Literal(1)
) : CharReferenceRange(),
    Range<CharReference> by RangeImpl(start, endInclusive),
    ProgressionInternal<CharReference, IntReference> by ProgressionImpl(start, endInclusive, step)

internal class IntReferenceRangeImpl(
    start: IntReference,
    endInclusive: IntReference,
    step: IntReference = LiteralScopeImpl.Literal(1)
) : IntReferenceRange(),
    Range<IntReference> by RangeImpl(start, endInclusive),
    ProgressionInternal<IntReference, IntReference> by
    ProgressionImpl(start, endInclusive, step)

internal class LongReferenceRangeImpl(
    start: LongReference,
    endInclusive: LongReference,
    step: LongReference = LiteralScopeImpl.Literal(1L)
) : LongReferenceRange(),
    Range<LongReference> by RangeImpl(start, endInclusive),
    ProgressionInternal<LongReference, LongReference> by
    ProgressionImpl(start, endInclusive, step)

internal class FloatReferenceRangeImpl(
    start: FloatReference,
    endInclusive: FloatReference
) : FloatReferenceRange(),
    Range<FloatReference> by RangeImpl(start, endInclusive)

internal class DoubleReferenceRangeImpl(
    start: DoubleReference,
    endInclusive: DoubleReference
) : DoubleReferenceRange(),
    Range<DoubleReference> by RangeImpl(start, endInclusive)