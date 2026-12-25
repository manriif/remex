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
@file:Suppress("FunctionName")

package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.range.LongReferenceRangeImpl
import remex.client.compiler.range.ProgressionImpl
import remex.client.compiler.range.ProgressionKind
import remex.client.compiler.reference.capability.BitwiseOperable
import remex.client.compiler.reference.capability.BitwiseOperableImpl
import remex.client.compiler.reference.capability.IntegerNarrowable
import remex.client.compiler.reference.capability.IntegerNarrowableImpl
import remex.client.compiler.reference.capability.Numeric
import remex.client.compiler.reference.capability.NumericImpl
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
import remex.reference.ByteReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference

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
        ProgressionImpl(this, other, Literals.Literal(1L), ProgressionKind.DownTo)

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
}

internal val LongReference.impl: LongReferenceImpl
    get() = resolved()
