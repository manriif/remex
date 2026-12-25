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
package remex.client.compiler.reference

import remex.client.dsl.BlockScope
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.TypedReference

/**
 * A key of a comparator, in ascending order unless descending.
 */
internal sealed interface ComparatorKey<in T> {

    val descending: Boolean

    fun reversed(): ComparatorKey<T>

    /**
     * The values in the order of what the selector gives, a null key first.
     */
    class Selector<in T>(
        val selector: BlockScope<*>.(value: T) -> OptionalReference<TypedReference<Comparable<*>>>,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Selector(selector, !descending)
    }

    /**
     * The values in the order the comparison gives, negative when the first one comes first.
     */
    class Comparison<in T>(
        val comparison: BlockScope<*>.(a: T, b: T) -> IntReference,
        override val descending: Boolean
    ) : ComparatorKey<T> {

        override fun reversed(): ComparatorKey<T> = Comparison(comparison, !descending)
    }
}
