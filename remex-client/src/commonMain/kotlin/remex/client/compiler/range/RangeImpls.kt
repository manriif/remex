package remex.client.compiler.range

import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.dsl.range.CharReferenceRange
import remex.client.dsl.range.DoubleReferenceRange
import remex.client.dsl.range.FloatReferenceRange
import remex.client.dsl.range.IntReferenceRange
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Range
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference

internal class CharReferenceRangeImpl(
    start: CharReference,
    end: CharReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : ProgressionImpl<CharReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    CharReferenceRange,
    Range<CharReference> by RangeImpl(start, end, endExclusive)

internal class IntReferenceRangeImpl(
    start: IntReference,
    end: IntReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : ProgressionImpl<IntReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    IntReferenceRange,
    Range<IntReference> by RangeImpl(start, end, endExclusive)

internal class LongReferenceRangeImpl(
    start: LongReference,
    end: LongReference,
    step: LongReference = LiteralScopeImpl.Literal(1L),
    endExclusive: Boolean = false
) : ProgressionImpl<LongReference, LongReference>(start, end, step, progressionKind(endExclusive)),
    LongReferenceRange,
    Range<LongReference> by RangeImpl(start, end, endExclusive)

internal class FloatReferenceRangeImpl(
    start: FloatReference,
    end: FloatReference,
    endExclusive: Boolean = false
) : FloatReferenceRange,
    Range<FloatReference> by RangeImpl(start, end, endExclusive)

internal class DoubleReferenceRangeImpl(
    start: DoubleReference,
    end: DoubleReference,
    endExclusive: Boolean = false
) : DoubleReferenceRange,
    Range<DoubleReference> by RangeImpl(start, end, endExclusive)

private fun progressionKind(endExclusive: Boolean): ProgressionKind =
    if (endExclusive) Until else To
