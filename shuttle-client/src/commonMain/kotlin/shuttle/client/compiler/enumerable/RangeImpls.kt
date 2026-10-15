package shuttle.client.compiler.enumerable

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.dsl.enumerable.CharReferenceRange
import shuttle.client.dsl.enumerable.DoubleReferenceRange
import shuttle.client.dsl.enumerable.FloatReferenceRange
import shuttle.client.dsl.enumerable.IntReferenceRange
import shuttle.client.dsl.enumerable.LongReferenceRange
import shuttle.client.dsl.enumerable.ProgressionInternal
import shuttle.client.dsl.enumerable.Range
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference

internal class CharReferenceRangeImpl(
    start: CharReference,
    end: CharReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : CharReferenceRange(),
    Range<CharReference> by RangeImpl(start, end, endExclusive),
    ProgressionInternal<CharReference, IntReference> by
    ProgressionImpl(start, end, step, progressionKind(endExclusive))

internal class IntReferenceRangeImpl(
    start: IntReference,
    end: IntReference,
    step: IntReference = LiteralScopeImpl.Literal(1),
    endExclusive: Boolean = false
) : IntReferenceRange(),
    Range<IntReference> by RangeImpl(start, end, endExclusive),
    ProgressionInternal<IntReference, IntReference> by
    ProgressionImpl(start, end, step, progressionKind(endExclusive))

internal class LongReferenceRangeImpl(
    start: LongReference,
    end: LongReference,
    step: LongReference = LiteralScopeImpl.Literal(1L),
    endExclusive: Boolean = false
) : LongReferenceRange(),
    Range<LongReference> by RangeImpl(start, end, endExclusive),
    ProgressionInternal<LongReference, LongReference> by
    ProgressionImpl(start, end, step, progressionKind(endExclusive))

internal class FloatReferenceRangeImpl(
    start: FloatReference,
    end: FloatReference,
    endExclusive: Boolean = false
) : FloatReferenceRange(),
    Range<FloatReference> by RangeImpl(start, end, endExclusive)

internal class DoubleReferenceRangeImpl(
    start: DoubleReference,
    end: DoubleReference,
    endExclusive: Boolean = false
) : DoubleReferenceRange(),
    Range<DoubleReference> by RangeImpl(start, end, endExclusive)

private fun progressionKind(endExclusive: Boolean): ProgressionKind =
    if (endExclusive) ProgressionKind.Until else ProgressionKind.To
