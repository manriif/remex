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
package remex.client.adapter

import remex.adapter.Adapter
import remex.adapter.NoElementAdapter
import remex.annotation.RemexGeneratedApi
import remex.client.dsl.ExpressionScope
import remex.reference.ArrayReference

/**
 * Returns the array that a `vararg` parameter of a service function takes, holding [elements], like
 * in Kotlin. The generated functions call it.
 *
 * An empty array takes the type of its elements from [adapter]. Without [adapter], only the
 * function that the array is passed to reads its elements.
 */
@RemexGeneratedApi
public fun <E> ExpressionScope<*>.varargOf(
    elements: Array<out E>,
    adapter: Adapter<*, E>? = null
): ArrayReference<E> = InBlock {
    when {
        elements.isNotEmpty() -> ArrayOf(elements.first(), *elements.copyOfRange(1, elements.size))
        adapter != null -> ArrayOf(adapter)
        else -> ArrayOf(NoElementAdapter())
    }
}

/**
 * Returns the array that the program holds, passed to a `vararg` parameter of a service function
 * like Kotlin's spread `*array`. The generated functions call it.
 */
@RemexGeneratedApi
@Suppress("UnusedReceiverParameter")
public fun <E> ExpressionScope<*>.varargOf(
    elements: ArrayReference<E>,
    adapter: Adapter<*, E>? = null
): ArrayReference<E> = elements
