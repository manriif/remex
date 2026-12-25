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

package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.BooleanReference
import remex.reference.Reference

/**
 * A range of values, like Kotlin's `ClosedRange` or `OpenEndRange`, made with `..` or `RangeUntil`,
 * as in `Literal(1)..limit`.
 *
 * Hold it with `by` to read its bounds once, as in `val window by Literal(0)..last`. With `=`, the
 * bounds are read again at each use. A `When` branch takes Kotlin ranges only, so test this one
 * with a condition, like `(range Contains value) { ... }`.
 *
 * @param T the type of the values
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Range<T> : Reference {

    /**
     * Tells whether the range holds [other], like Kotlin's `in`, as in `range Contains value`.
     */
    public infix fun Contains(other: T): BooleanReference
}
