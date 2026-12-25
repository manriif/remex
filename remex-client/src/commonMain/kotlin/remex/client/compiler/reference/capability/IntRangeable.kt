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

package remex.client.compiler.reference.capability

import remex.client.dsl.range.IntReferenceRange
import remex.client.dsl.range.LongReferenceRange
import remex.client.dsl.range.Progression
import remex.reference.ByteReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.ShortReference

internal interface IntRangeable {

    fun RangeTo(other: ByteReference): IntReferenceRange

    fun RangeUntil(other: ByteReference): IntReferenceRange

    infix fun DownTo(other: ByteReference): Progression<IntReference, IntReference>

    fun RangeTo(other: ShortReference): IntReferenceRange

    fun RangeUntil(other: ShortReference): IntReferenceRange

    infix fun DownTo(other: ShortReference): Progression<IntReference, IntReference>

    fun RangeTo(other: IntReference): IntReferenceRange

    fun RangeUntil(other: IntReference): IntReferenceRange

    infix fun DownTo(other: IntReference): Progression<IntReference, IntReference>

    fun RangeTo(other: LongReference): LongReferenceRange

    fun RangeUntil(other: LongReference): LongReferenceRange

    infix fun DownTo(other: LongReference): Progression<LongReference, LongReference>
}
