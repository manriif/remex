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

import remex.adapter.Adapter
import remex.annotation.ElementAdapter
import remex.annotation.Suspending
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.append
import remex.client.compiler.reference.concat
import remex.client.compiler.reference.elementAt
import remex.client.compiler.reference.emptyList
import remex.client.compiler.reference.equalTo
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.indexOf
import remex.client.compiler.reference.lastIndexOf
import remex.client.compiler.reference.listOfElements
import remex.client.compiler.reference.mutableSubList
import remex.client.compiler.reference.subList
import remex.client.compiler.reference.text
import remex.client.compiler.reference.toList
import remex.client.compiler.reference.without
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.StringReference

/**
 * The operations of read-only lists, like Kotlin's `List`.
 *
 * A list from a model, from a function or from `ListOf` never changes. `MutableListOf` creates a
 * list that the program changes.
 */
public interface ListOperations {

    /**
     * Returns an empty read-only list, like Kotlin's `emptyList`, whose elements have the type of
     * [adapter], as in `EmptyList(String.adapter)`.
     */
    public fun <T, E> EmptyList(@ElementAdapter adapter: Adapter<T, E>): ListReference<E> =
        emptyList(adapter)

    /**
     * Creates a read-only list of the elements, in order, like Kotlin's `listOf`.
     */
    public fun <E> ListOf(first: E, vararg rest: E): ListReference<E> =
        listOfElements(first, rest.toList())

    ///////////////////////////////////////////////////////////////////////////
    // Access
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the element at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> ListReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    /**
     * Returns the element at [index], as in `list[index]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ListReference<E>.get(index: IntReference): E = Get(index)

    /**
     * Returns the element at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> ListReference<E>.Get(index: Int): E =
        impl.elementAt(Literals.Literal(index))

    /**
     * Returns the element at [index], as in `list[0]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ListReference<E>.get(index: Int): E = Get(index)

    ///////////////////////////////////////////////////////////////////////////
    // Search
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the index of the first [element], or -1 if the list holds none, like Kotlin's
     * `indexOf`. Models are equal when their fields are.
     */
    public fun <E> ListReference<E>.IndexOf(element: E): IntReference = impl.indexOf(element)

    /**
     * Returns the index of the last [element], or -1 if the list holds none, like Kotlin's
     * `lastIndexOf`.
     */
    public fun <E> ListReference<E>.LastIndexOf(element: E): IntReference =
        impl.lastIndexOf(element)

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns a new list of the elements from [fromIndex], included, to [toIndex], excluded, like
     * Kotlin's `subList`.
     *
     * @throws IndexOutOfBoundsException if an index is out of bounds
     */
    public fun <E> ListReference<E>.SubList(
        fromIndex: IntReference,
        toIndex: IntReference
    ): ListReference<E> = impl.subList(fromIndex, toIndex)

    /**
     * Returns a view of the elements from [fromIndex], included, to [toIndex], excluded, like the
     * `subList` of a Kotlin mutable list. Changing the view changes this list, and the other way
     * around.
     *
     * @throws IndexOutOfBoundsException if an index is out of bounds
     */
    public fun <E> MutableListReference<E>.SubList(
        fromIndex: IntReference,
        toIndex: IntReference
    ): MutableListReference<E> = impl.mutableSubList(fromIndex, toIndex)

    /**
     * Returns a new list of the elements, then those of [other], like Kotlin's `plus`.
     */
    public fun <E> ListReference<E>.Plus(other: CollectionReference<E>): ListReference<E> =
        impl.concat(other)

    /**
     * Returns a new list of the elements, then those of [other], as in `list + other`.
     */
    public operator fun <E> ListReference<E>.plus(
        other: CollectionReference<E>
    ): ListReference<E> = Plus(other)

    /**
     * Returns a new list of the elements, then [element], like Kotlin's `plus`.
     */
    public fun <E> ListReference<E>.Plus(element: E): ListReference<E> = impl.append(element)

    /**
     * Returns a new list of the elements, then [element], as in `list + element`.
     */
    public operator fun <E> ListReference<E>.plus(element: E): ListReference<E> = Plus(element)

    /**
     * Returns a new list of the elements that [other] does not hold, like Kotlin's `minus`.
     */
    public fun <E> ListReference<E>.Minus(other: CollectionReference<E>): ListReference<E> =
        impl.without(other.impl)

    /**
     * Returns a new list of the elements that [other] does not hold, as in `list - other`.
     */
    public operator fun <E> ListReference<E>.minus(
        other: CollectionReference<E>
    ): ListReference<E> = Minus(other)

    /**
     * Returns a new list of the elements without the first occurrence of [element], like Kotlin's
     * `minus`.
     */
    public fun <E> ListReference<E>.Minus(element: E): ListReference<E> =
        impl.without(element)

    /**
     * Returns a new list of the elements without the first occurrence of [element], as in `list -
     * element`.
     */
    public operator fun <E> ListReference<E>.minus(element: E): ListReference<E> = Minus(element)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Collects this flow to its end into a new list, like Kotlin's `toList`.
     */
    @Suspending
    public fun <E> FlowReference<E>.ToList(): ListReference<E> = toList()

    /**
     * Returns the text of the list, like Kotlin's `toString`, as in `[a, b]`.
     */
    public fun <E> ListReference<E>.ToString(): StringReference = impl.text()

    /**
     * Tells whether this list equals [other], like Kotlin's `==`, with equal elements in the same
     * order.
     */
    public infix fun <E> ListReference<E>.Equals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl)

    /**
     * Tells whether this list differs from [other], in its size or an element.
     */
    public infix fun <E> ListReference<E>.NotEquals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl).impl.Not()
}
