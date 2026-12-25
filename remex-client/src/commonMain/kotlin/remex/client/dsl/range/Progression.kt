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
import remex.reference.Reference

/**
 * A progression that a `For` runs through, like Kotlin's `IntProgression`, from a bound to another
 * by a step, as in `Literal(10) DownTo Literal(0) Step Literal(2)`.
 *
 * Like a range, hold it with `by` to read its bounds and its step once.
 *
 * @param T the type of the values
 * @param S the type of the step
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Progression<T, S> : Reference {

    /**
     * Returns a progression of the same bounds that moves by [value] at each step, like Kotlin's
     * `step`.
     *
     * @throws IllegalArgumentException if [value] is not positive
     */
    public infix fun Step(value: S): Progression<T, S>
}
