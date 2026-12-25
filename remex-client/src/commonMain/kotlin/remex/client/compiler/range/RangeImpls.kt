/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.range

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.Leaf
import remex.client.compiler.reference.zipLeaves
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

/**
 * A range or a progression, which a program holds like the pair of its bounds.
 */
internal sealed interface RangeInternal {

    /**
     * The same range, each bound combined with the one of [other] at the same place, as
     * [remex.client.compiler.reference.zipLeaves] does. [other] is of the same class.
     */
    fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal
}

// A range keeps its step of one as it is, so a loop over a range that the program holds counts
// without a local.

internal class CharReferenceRangeImpl(
    start: CharReference,
    end: CharReference,
    step: IntReference = Literals.Literal(1),
    private val endExclusive: Boolean = false
) : ProgressionImpl<CharReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    CharReferenceRange,
    Range<CharReference> by RangeImpl(start, end, endExclusive) {

    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        val range = other as CharReferenceRangeImpl?

        return CharReferenceRangeImpl(
            start = start.zipLeaves(range?.start, combine),
            end = end.zipLeaves(range?.end, combine),
            step = step,
            endExclusive = endExclusive
        )
    }
}

internal class IntReferenceRangeImpl(
    start: IntReference,
    end: IntReference,
    step: IntReference = Literals.Literal(1),
    private val endExclusive: Boolean = false
) : ProgressionImpl<IntReference, IntReference>(start, end, step, progressionKind(endExclusive)),
    IntReferenceRange,
    Range<IntReference> by RangeImpl(start, end, endExclusive) {

    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        val range = other as IntReferenceRangeImpl?

        return IntReferenceRangeImpl(
            start = start.zipLeaves(range?.start, combine),
            end = end.zipLeaves(range?.end, combine),
            step = step,
            endExclusive = endExclusive
        )
    }
}

internal class LongReferenceRangeImpl(
    start: LongReference,
    end: LongReference,
    step: LongReference = Literals.Literal(1L),
    private val endExclusive: Boolean = false
) : ProgressionImpl<LongReference, LongReference>(start, end, step, progressionKind(endExclusive)),
    LongReferenceRange,
    Range<LongReference> by RangeImpl(start, end, endExclusive) {

    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        val range = other as LongReferenceRangeImpl?

        return LongReferenceRangeImpl(
            start = start.zipLeaves(range?.start, combine),
            end = end.zipLeaves(range?.end, combine),
            step = step,
            endExclusive = endExclusive
        )
    }
}

internal class FloatReferenceRangeImpl(
    private val start: FloatReference,
    private val end: FloatReference,
    private val endExclusive: Boolean = false
) : FloatReferenceRange,
    RangeInternal,
    Range<FloatReference> by RangeImpl(start, end, endExclusive) {

    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        val range = other as FloatReferenceRangeImpl?

        return FloatReferenceRangeImpl(
            start = start.zipLeaves(range?.start, combine),
            end = end.zipLeaves(range?.end, combine),
            endExclusive = endExclusive
        )
    }
}

internal class DoubleReferenceRangeImpl(
    private val start: DoubleReference,
    private val end: DoubleReference,
    private val endExclusive: Boolean = false
) : DoubleReferenceRange,
    RangeInternal,
    Range<DoubleReference> by RangeImpl(start, end, endExclusive) {

    override fun zip(other: RangeInternal?, combine: (Leaf, Leaf?) -> Operand): RangeInternal {
        val range = other as DoubleReferenceRangeImpl?

        return DoubleReferenceRangeImpl(
            start = start.zipLeaves(range?.start, combine),
            end = end.zipLeaves(range?.end, combine),
            endExclusive = endExclusive
        )
    }
}

private fun progressionKind(endExclusive: Boolean): ProgressionKind =
    if (endExclusive) Until else To
