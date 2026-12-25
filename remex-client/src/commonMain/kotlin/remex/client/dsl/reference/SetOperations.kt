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

package remex.client.dsl.reference

import remex.adapter.Adapter
import remex.annotation.ElementAdapter
import remex.client.compiler.reference.emptySet
import remex.client.compiler.reference.excluding
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.including
import remex.client.compiler.reference.listOfElements
import remex.client.compiler.reference.sameElements
import remex.client.compiler.reference.text
import remex.client.compiler.reference.toSet
import remex.client.compiler.reference.union
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.SetReference
import remex.reference.StringReference

/**
 * The operations of read-only sets, like Kotlin's `Set`, whose elements are distinct and keep the
 * order of their first insertion.
 *
 * `MutableSetOf` creates a set that the program changes.
 */
public interface SetOperations {

    /**
     * Creates a read-only set of the distinct elements, in their first order, like Kotlin's
     * `setOf`.
     */
    public fun <E> SetOf(first: E, vararg rest: E): SetReference<E> =
        listOfElements(first, rest.toList()).impl.toSet()

    /**
     * Returns an empty read-only set, like Kotlin's `emptySet`, whose elements have the type of
     * [adapter].
     */
    public fun <T, E> EmptySet(@ElementAdapter adapter: Adapter<T, E>): SetReference<E> =
        emptySet(adapter)

    ///////////////////////////////////////////////////////////////////////////
    // Sets
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns a new set of the elements, then those of [other] that it lacks, like Kotlin's `plus`.
     */
    public fun <E> SetReference<E>.Plus(other: CollectionReference<E>): SetReference<E> =
        impl.union(other.impl)

    /**
     * Returns a new set of the elements, then those of [other] that it lacks, as in `set + other`.
     */
    public operator fun <E> SetReference<E>.plus(
        other: CollectionReference<E>
    ): SetReference<E> = Plus(other)

    /**
     * Returns a new set of the elements, then [element] when it is absent, like Kotlin's `plus`.
     */
    public fun <E> SetReference<E>.Plus(element: E): SetReference<E> = impl.including(element)

    /**
     * Returns a new set of the elements, then [element] when it is absent, as in `set + element`.
     */
    public operator fun <E> SetReference<E>.plus(element: E): SetReference<E> = Plus(element)

    /**
     * Returns a new set of the elements that [other] does not hold, like Kotlin's `minus`.
     */
    public fun <E> SetReference<E>.Minus(other: CollectionReference<E>): SetReference<E> =
        impl.excluding(other.impl)

    /**
     * Returns a new set of the elements that [other] does not hold, as in `set - other`.
     */
    public operator fun <E> SetReference<E>.minus(
        other: CollectionReference<E>
    ): SetReference<E> = Minus(other)

    /**
     * Returns a new set of the elements without [element], like Kotlin's `minus`.
     */
    public fun <E> SetReference<E>.Minus(element: E): SetReference<E> = impl.excluding(element)

    /**
     * Returns a new set of the elements without [element], as in `set - element`.
     */
    public operator fun <E> SetReference<E>.minus(element: E): SetReference<E> = Minus(element)

    ///////////////////////////////////////////////////////////////////////////
    // Text and equality
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the text of the set, like Kotlin's `toString`, as in `[a, b]`.
     */
    public fun <E> SetReference<E>.ToString(): StringReference = impl.text()

    /**
     * Tells whether this set equals [other], like Kotlin's `==`, with equal elements in any order.
     */
    public infix fun <E> SetReference<E>.Equals(other: SetReference<E>): BooleanReference =
        impl.sameElements(other.impl)

    /**
     * Tells whether this set differs from [other] in an element.
     */
    public infix fun <E> SetReference<E>.NotEquals(other: SetReference<E>): BooleanReference =
        impl.sameElements(other.impl).impl.Not()
}
