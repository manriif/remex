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

package remex.client.dsl

import remex.adapter.Adapter
import remex.annotation.ElementAdapter
import remex.client.dsl.reference.ComparatorReference
import remex.client.dsl.reference.MutableCollectionReference
import remex.client.dsl.reference.MutableEntryReference
import remex.client.dsl.reference.MutableListReference
import remex.client.dsl.reference.MutableMapReference
import remex.client.dsl.reference.MutableSetReference
import remex.client.dsl.reference.StringBuilderReference
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CollectionReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.StringReference
import remex.reference.TypedReference

/**
 * The collections that a program creates and changes: lists, sets, maps, arrays and builders, like
 * the Kotlin functions of the same names.
 *
 * A mutable collection is created once, where it is written, so every use changes the same one. The
 * lambdas of these functions run in place, like those of Kotlin inline functions, so they can
 * `Return` from the program. A result is read where it is given, so later changes of the collection
 * do not reach it.
 *
 * ```kotlin
 * val titles by MutableListOf(String.adapter)
 *
 * For(notes) { _, note ->
 *     titles.Add(note.Title)
 * }
 *
 * titles.Sort()
 * ```
 *
 * @param Return the type that `Return` gives back inside the lambdas
 */
@BlockDsl
public interface CollectionScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates an array of the elements, in order, like Kotlin's `arrayOf`.
     */
    public fun <E> ArrayOf(first: E, vararg rest: E): ArrayReference<E>

    /**
     * Creates a mutable list of the elements, in order, like Kotlin's `mutableListOf`, as in
     * `MutableListOf(Literal(1), Literal(2))`.
     */
    public fun <E> MutableListOf(first: E, vararg rest: E): MutableListReference<E>

    /**
     * Creates an empty mutable list, like Kotlin's `mutableListOf`, whose elements have the type of
     * [adapter], as in `MutableListOf(String.adapter)`.
     */
    public fun <T, E> MutableListOf(@ElementAdapter adapter: Adapter<T, E>): MutableListReference<E>

    /**
     * Creates a mutable set of the distinct elements, in their first order, like Kotlin's
     * `mutableSetOf`.
     */
    public fun <E> MutableSetOf(first: E, vararg rest: E): MutableSetReference<E>

    /**
     * Creates an empty mutable set, like Kotlin's `mutableSetOf`, whose elements have the type of
     * [adapter], as in `MutableSetOf(Int.adapter)`.
     */
    public fun <T, E> MutableSetOf(@ElementAdapter adapter: Adapter<T, E>): MutableSetReference<E>

    /**
     * Returns a new mutable list of the elements, like Kotlin's `toMutableList`. It copies the
     * collection, not its elements.
     */
    public fun <E> CollectionReference<E>.ToMutableList(): MutableListReference<E>

    /**
     * Returns a new mutable list of the elements, like Kotlin's `toMutableList`.
     */
    public fun <E> ArrayReference<E>.ToMutableList(): MutableListReference<E>

    /**
     * Returns a new mutable set of the distinct elements, like Kotlin's `toMutableSet`.
     */
    public fun <E> CollectionReference<E>.ToMutableSet(): MutableSetReference<E>

    /**
     * Returns a new mutable set of the distinct elements, like Kotlin's `toMutableSet`.
     */
    public fun <E> ArrayReference<E>.ToMutableSet(): MutableSetReference<E>

    /**
     * Creates an array of [size] elements, each one given by [init] from its index, like Kotlin's
     * `Array(size) { index -> ... }`.
     *
     * ```kotlin
     * val squares by Array(Literal(5)) { index -> index * index }
     * ```
     */
    public fun <E> Array(
        size: IntReference,
        init: @BlockDsl BlockScope<Return>.(index: IntReference) -> E
    ): ArrayReference<E>

    /**
     * Creates an empty array, like Kotlin's `emptyArray`, whose elements have the type of
     * [adapter].
     */
    public fun <T, E> ArrayOf(@ElementAdapter adapter: Adapter<T, E>): ArrayReference<E>

    /**
     * Returns a new array of the same elements, like Kotlin's `copyOf`.
     */
    public fun <E> ArrayReference<E>.CopyOf(): ArrayReference<E>

    /**
     * Returns a new array of the elements, like Kotlin's `toTypedArray`, or `toIntArray` and the
     * others for a collection of builtins.
     */
    public fun <E> CollectionReference<E>.ToTypedArray(): ArrayReference<E>

    /**
     * Returns a new array of the characters of this string, like Kotlin's `toCharArray`.
     */
    public fun StringReference.ToCharArray(): ArrayReference<CharReference>

    /**
     * Returns a new array of the elements, then [element], like Kotlin's `plus`.
     */
    public fun <E> ArrayReference<E>.Plus(element: E): ArrayReference<E>

    /**
     * Returns a new array of the elements, then [element], as in `array + element`.
     */
    public operator fun <E> ArrayReference<E>.plus(element: E): ArrayReference<E> = Plus(element)

    /**
     * Returns a new array of the elements, then those of [elements], like Kotlin's `plus`.
     */
    public fun <E> ArrayReference<E>.Plus(elements: CollectionReference<E>): ArrayReference<E>

    /**
     * Returns a new array of the elements, then those of [elements], as in `array + list`.
     */
    public operator fun <E> ArrayReference<E>.plus(
        elements: CollectionReference<E>
    ): ArrayReference<E> = Plus(elements)

    /**
     * Returns a new array of the elements, then those of [elements], like Kotlin's `plus`.
     */
    public fun <E> ArrayReference<E>.Plus(elements: ArrayReference<E>): ArrayReference<E>

    /**
     * Returns a new array of the elements, then those of [elements], as in `array + other`.
     */
    public operator fun <E> ArrayReference<E>.plus(
        elements: ArrayReference<E>
    ): ArrayReference<E> = Plus(elements)

    /**
     * Replaces the element at [index] with [value], like Kotlin's `array[index] = value`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> ArrayReference<E>.Set(index: IntReference, value: E)

    /**
     * Replaces the element at [index] with [value], as in `array[index] = value`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ArrayReference<E>.set(index: IntReference, value: E)

    /**
     * Replaces the element at [index] with [value], as in `array[0] = value`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> ArrayReference<E>.set(index: Int, value: E)

    /**
     * Replaces the byte at [index] with [value], like Kotlin's `bytes[index] = value`.
     *
     * The array is shared like in Kotlin, so a service function that fills an array that the
     * program passes writes into the same array.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun ByteArrayReference.Set(index: IntReference, value: ByteReference)

    /**
     * Replaces the byte at [index] with [value], as in `bytes[index] = value`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun ByteArrayReference.set(index: IntReference, value: ByteReference)

    /**
     * Replaces the byte at [index] with [value], as in `bytes[0] = value`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun ByteArrayReference.set(index: Int, value: ByteReference)

    /**
     * Adds [element], like Kotlin's `add`, and tells whether the collection changed.
     *
     * A list always adds it, at its end. A set adds it only when it is absent.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.Add(element: E): BooleanReference

    /**
     * Adds every element of [elements], like Kotlin's `addAll`, and tells whether the collection
     * changed.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.AddAll(
        elements: CollectionReference<E>
    ): BooleanReference

    /**
     * Removes the first occurrence of [element], like Kotlin's `remove`, and tells whether the
     * collection held it.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.Remove(element: E): BooleanReference

    /**
     * Removes the elements that [elements] holds, like Kotlin's `removeAll`, and tells whether the
     * collection changed.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RemoveAll(
        elements: CollectionReference<E>
    ): BooleanReference

    /**
     * Keeps only the elements that [elements] holds, like Kotlin's `retainAll`, and tells whether
     * the collection changed.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.RetainAll(
        elements: CollectionReference<E>
    ): BooleanReference

    /**
     * Removes every element, like Kotlin's `clear`.
     */
    public fun <E> MutableCollectionReference<E>.Clear()

    /**
     * Adds [element], as in `list += element`.
     */
    public operator fun <E> MutableCollectionReference<E>.plusAssign(element: E)

    /**
     * Adds every element of [elements], as in `list += others`.
     */
    public operator fun <E> MutableCollectionReference<E>.plusAssign(
        elements: CollectionReference<E>
    )

    /**
     * Removes the first occurrence of [element], as in `list -= element`.
     */
    public operator fun <E> MutableCollectionReference<E>.minusAssign(element: E)

    /**
     * Removes the elements that [elements] holds, as in `list -= others`.
     */
    public operator fun <E> MutableCollectionReference<E>.minusAssign(
        elements: CollectionReference<E>
    )

    ///////////////////////////////////////////////////////////////////////////
    // Mutable lists
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Inserts [element] at [index], like Kotlin's `add(index, element)`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun <E> MutableListReference<E>.Add(index: IntReference, element: E)

    /**
     * Removes the element at [index] and returns it, like Kotlin's `removeAt`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.RemoveAt(index: IntReference): E

    /**
     * Replaces the element at [index] with [element], like Kotlin's `set`, and returns the former
     * one.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.Set(index: IntReference, element: E): E

    /**
     * Replaces the element at [index] with [element], as in `list[index] = element`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> MutableListReference<E>.set(index: IntReference, element: E)

    /**
     * Replaces the element at [index] with [element], as in `list[0] = element`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun <E> MutableListReference<E>.set(index: Int, element: E)

    ///////////////////////////////////////////////////////////////////////////
    // In place
    ///////////////////////////////////////////////////////////////////////////

    // An array or a mutable list changes its own elements, like Kotlin's fill, sort and reverse.

    /**
     * Sets every element to [element], like Kotlin's `fill`.
     */
    public fun <E> ArrayReference<E>.Fill(element: E)

    /**
     * Sorts the elements in their natural order, in place, like Kotlin's `sort`.
     */
    public fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.Sort()

    /**
     * Sorts the elements in their reverse natural order, in place, like Kotlin's `sortDescending`.
     */
    public fun <B : TypedReference<Comparable<*>>> ArrayReference<B>.SortDescending()

    /**
     * Sorts the elements in place by the key that [selector] gives, like Kotlin's `sortBy`. The
     * sort is stable.
     */
    public fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    /**
     * Sorts the elements in place by the key that [selector] gives, in descending order, like
     * Kotlin's `sortByDescending`. The sort is stable.
     */
    public fun <T, K : TypedReference<Comparable<*>>> ArrayReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    /**
     * Sorts the elements in place with [comparator], like Kotlin's `sortWith`. The sort is stable.
     */
    public fun <T> ArrayReference<T>.SortWith(comparator: ComparatorReference<T>)

    /**
     * Reverses the order of the elements in place, like Kotlin's `reverse`.
     */
    public fun <E> ArrayReference<E>.Reverse()

    /**
     * Sets every element to [element], like Kotlin's `fill`.
     */
    public fun <E> MutableListReference<E>.Fill(element: E)

    /**
     * Sorts the elements in their natural order, in place, like Kotlin's `sort`.
     */
    public fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.Sort()

    /**
     * Sorts the elements in their reverse natural order, in place, like Kotlin's `sortDescending`.
     */
    public fun <B : TypedReference<Comparable<*>>> MutableListReference<B>.SortDescending()

    /**
     * Sorts the elements in place by the key that [selector] gives, like Kotlin's `sortBy`. The
     * sort is stable.
     *
     * ```kotlin
     * notes.SortBy { note -> note.Title }
     * ```
     */
    public fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortBy(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    /**
     * Sorts the elements in place by the key that [selector] gives, in descending order, like
     * Kotlin's `sortByDescending`. The sort is stable.
     */
    public fun <T, K : TypedReference<Comparable<*>>> MutableListReference<T>.SortByDescending(
        selector: @BlockDsl BlockScope<Return>.(value: T) -> K
    )

    /**
     * Sorts the elements in place with [comparator], like Kotlin's `sortWith`. The sort is stable.
     */
    public fun <T> MutableListReference<T>.SortWith(comparator: ComparatorReference<T>)

    /**
     * Reverses the order of the elements in place, like Kotlin's `reverse`.
     */
    public fun <E> MutableListReference<E>.Reverse()

    ///////////////////////////////////////////////////////////////////////////
    // Mutable maps
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a mutable map of the pairs, like Kotlin's `mutableMapOf`, as in
     * `MutableMapOf(Literal("a") To Literal(1))`. A repeated key keeps its first place and its last
     * value.
     */
    public fun <K, V> MutableMapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MutableMapReference<K, V>

    /**
     * Creates an empty mutable map, like Kotlin's `mutableMapOf`, whose keys and values have the
     * types of [key] and [value], as in `MutableMapOf(String.adapter, Int.adapter)`.
     */
    public fun <KT, K, VT, V> MutableMapOf(
        @ElementAdapter key: Adapter<KT, K>,
        @ElementAdapter value: Adapter<VT, V>
    ): MutableMapReference<K, V>

    /**
     * Returns a new mutable map of the entries, like Kotlin's `toMutableMap`. It copies the map,
     * not its keys and values.
     */
    public fun <K, V> MapReference<K, V>.ToMutableMap(): MutableMapReference<K, V>

    /**
     * Puts [value] for [key], like Kotlin's `put`, and returns the value that it replaced, or null.
     * A key already present keeps its place in the order.
     */
    @IgnorableReturnValue
    public fun <K, V> MutableMapReference<K, V>.Put(key: K, value: V): OptionalReference<V>

    /**
     * Puts [value] for [key], as in `map[key] = value`.
     */
    public operator fun <K, V> MutableMapReference<K, V>.set(key: K, value: V)

    /**
     * Removes the entry of [key], like Kotlin's `remove`, and returns its value, or null when there
     * was none.
     */
    @IgnorableReturnValue
    public fun <K, V> MutableMapReference<K, V>.Remove(key: K): OptionalReference<V>

    /**
     * Replaces the value of this entry in its map, like Kotlin's `setValue`, and returns the former
     * value.
     */
    @IgnorableReturnValue
    public fun <K, V> MutableEntryReference<K, V>.SetValue(value: V): V

    /**
     * Puts every entry of [from], like Kotlin's `putAll`.
     */
    public fun <K, V> MutableMapReference<K, V>.PutAll(from: MapReference<K, V>)

    /**
     * Removes every entry, like Kotlin's `clear`.
     */
    public fun <K, V> MutableMapReference<K, V>.Clear()

    /**
     * Puts the entry of [pair], as in `map += key To value`.
     */
    public operator fun <K, V> MutableMapReference<K, V>.plusAssign(pair: PairReference<K, V>)

    /**
     * Puts every entry of [map], as in `map += others`.
     */
    public operator fun <K, V> MutableMapReference<K, V>.plusAssign(map: MapReference<K, V>)

    /**
     * Removes the entry of [key], as in `map -= key`.
     */
    public operator fun <K, V> MutableMapReference<K, V>.minusAssign(key: K)

    ///////////////////////////////////////////////////////////////////////////
    // Bulk additions and shuffles
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Adds every element of [elements], like Kotlin's `addAll`, and tells whether the collection
     * changed.
     */
    @IgnorableReturnValue
    public fun <E> MutableCollectionReference<E>.AddAll(
        elements: ArrayReference<E>
    ): BooleanReference

    /**
     * Inserts every element of [elements] at [index], like Kotlin's `addAll`, and tells whether the
     * list changed.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    @IgnorableReturnValue
    public fun <E> MutableListReference<E>.AddAll(
        index: IntReference,
        elements: CollectionReference<E>
    ): BooleanReference

    /**
     * Shuffles the elements in a random order, in place, like Kotlin's `shuffle`.
     */
    public fun <E> MutableListReference<E>.Shuffle()

    /**
     * Shuffles the elements in a random order, in place, like Kotlin's `shuffle`.
     */
    public fun <E> ArrayReference<E>.Shuffle()

    ///////////////////////////////////////////////////////////////////////////
    // Collection builders
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Builds a list with [builder], like Kotlin's `buildList`, whose elements have the type of
     * [adapter].
     *
     * ```kotlin
     * val squares by BuildList(Int.adapter) { list ->
     *     Repeat(Literal(3)) { index -> list.Add(index * index) }
     * }
     * ```
     */
    public fun <T, E> BuildList(
        @ElementAdapter adapter: Adapter<T, E>,
        builder: @BlockDsl BlockScope<Return>.(list: MutableListReference<E>) -> Unit
    ): ListReference<E>

    /**
     * Builds a set with [builder], like Kotlin's `buildSet`, whose elements have the type of
     * [adapter].
     */
    public fun <T, E> BuildSet(
        @ElementAdapter adapter: Adapter<T, E>,
        builder: @BlockDsl BlockScope<Return>.(set: MutableSetReference<E>) -> Unit
    ): SetReference<E>

    /**
     * Builds a map with [builder], like Kotlin's `buildMap`, whose keys and values have the types
     * of [key] and [value].
     */
    public fun <KT, K, VT, V> BuildMap(
        @ElementAdapter key: Adapter<KT, K>,
        @ElementAdapter value: Adapter<VT, V>,
        builder: @BlockDsl BlockScope<Return>.(map: MutableMapReference<K, V>) -> Unit
    ): MapReference<K, V>

    ///////////////////////////////////////////////////////////////////////////
    // String builder
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Builds a string with [builder], like Kotlin's `buildString`.
     *
     * ```kotlin
     * val line by BuildString { text ->
     *     text.Append("total: ")
     *     text.Append(total)
     * }
     * ```
     */
    public fun BuildString(
        builder: @BlockDsl BlockScope<Return>.(text: StringBuilderReference) -> Unit
    ): StringReference

    /**
     * Appends the text of [value], like Kotlin's `append`, or `null` when it is absent.
     */
    public fun StringBuilderReference.Append(value: OptionalReference<*>)

    /**
     * Appends the Kotlin text [value], like Kotlin's `append`.
     */
    public fun StringBuilderReference.Append(value: String)
}
