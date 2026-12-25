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
package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference

/**
 * A range of characters, as in `Literal('a')..Literal('z')`, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CharReferenceRange :
    Range<CharReference>,
    Progression<CharReference, IntReference>

/**
 * A range of `Int` values, as in `Literal(1)..count`, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface IntReferenceRange :
    Range<IntReference>,
    Progression<IntReference, IntReference>

/**
 * A range of `Long` values, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface LongReferenceRange :
    Range<LongReference>,
    Progression<LongReference, LongReference>

/**
 * A range of `Float` values, which tells whether it holds a value. Like in Kotlin, a `For` cannot
 * run through it.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FloatReferenceRange : Range<FloatReference>

/**
 * A range of `Double` values, which tells whether it holds a value. Like in Kotlin, a `For` cannot
 * run through it.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface DoubleReferenceRange : Range<DoubleReference>
