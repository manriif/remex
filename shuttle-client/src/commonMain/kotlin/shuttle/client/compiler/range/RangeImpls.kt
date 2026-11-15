package shuttle.client.compiler.range

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.range.CharReferenceRange
import shuttle.client.dsl.range.DoubleReferenceRange
import shuttle.client.dsl.range.FloatReferenceRange
import shuttle.client.dsl.range.IntReferenceRange
import shuttle.client.dsl.range.LongReferenceRange
import shuttle.client.dsl.range.Range
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference

@OptIn(ShuttleGeneratedApi::class)
internal class CharReferenceRangeImpl(
    start: CharReference,
    end: CharReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : ProgressionImpl<CharReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    CharReferenceRange,
    Range<CharReference> by RangeImpl(start, end, endExclusive)

@OptIn(ShuttleGeneratedApi::class)
internal class IntReferenceRangeImpl(
    start: IntReference,
    end: IntReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : ProgressionImpl<IntReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    IntReferenceRange,
    Range<IntReference> by RangeImpl(start, end, endExclusive)

@OptIn(ShuttleGeneratedApi::class)
internal class LongReferenceRangeImpl(
    start: LongReference,
    end: LongReference,
    step: LongReference = LiteralScopeImpl.Literal(1L),
    endExclusive: Boolean = false
) : ProgressionImpl<LongReference, LongReference>(start, end, step, progressionKind(endExclusive)),
    LongReferenceRange,
    Range<LongReference> by RangeImpl(start, end, endExclusive)

@OptIn(ShuttleGeneratedApi::class)
internal class FloatReferenceRangeImpl(
    start: FloatReference,
    end: FloatReference,
    endExclusive: Boolean = false
) : FloatReferenceRange,
    Range<FloatReference> by RangeImpl(start, end, endExclusive)

@OptIn(ShuttleGeneratedApi::class)
internal class DoubleReferenceRangeImpl(
    start: DoubleReference,
    end: DoubleReference,
    endExclusive: Boolean = false
) : DoubleReferenceRange,
    Range<DoubleReference> by RangeImpl(start, end, endExclusive)

private fun progressionKind(endExclusive: Boolean): ProgressionKind =
    if (endExclusive) Until else To
