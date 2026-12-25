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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.containsAll
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.size
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.IntReference

/**
 * The operations that lists and sets share, like Kotlin's `Collection`.
 *
 * The stdlib adds the other functions of the Kotlin collections, like `Map` and `Sum`.
 */
public interface CollectionOperations {

    /**
     * The number of elements, like Kotlin's `size`.
     */
    public val <E> CollectionReference<E>.Size: IntReference
        get() = impl.size

    /**
     * Tells whether the collection has no element, like Kotlin's `isEmpty`.
     */
    public fun <E> CollectionReference<E>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(Literals.Literal(0))

    /**
     * Tells whether the collection holds [element], like Kotlin's `contains`. Models are equal when
     * their fields are.
     */
    public infix fun <E> CollectionReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    /**
     * Tells whether the collection holds every element of [elements], like Kotlin's `containsAll`.
     */
    public infix fun <E> CollectionReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)
}
