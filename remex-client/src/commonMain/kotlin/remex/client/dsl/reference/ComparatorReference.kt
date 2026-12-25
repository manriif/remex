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
package remex.client.dsl.reference

import remex.client.compiler.reference.ComparatorKey

/**
 * An order of values, like a Kotlin `Comparator`, which the comparator functions of the stdlib
 * create, like `CompareBy`.
 *
 * Its first key decides, and the next ones break its ties. A selector cannot return from the
 * program, like the lambda of a Kotlin function that is not inline.
 *
 * ```kotlin
 * val sorted by notes.SortedWith(CompareBy({ it.Title }, { it.Updated }))
 * ```
 *
 * @param T the type of the values
 */
public class ComparatorReference<in T> internal constructor(
    internal val keys: List<ComparatorKey<T>>
)
