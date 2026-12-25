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
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.containsKey
import remex.client.compiler.reference.containsValue
import remex.client.compiler.reference.emptyMap
import remex.client.compiler.reference.entries
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.keys
import remex.client.compiler.reference.lookup
import remex.client.compiler.reference.mapOfEntries
import remex.client.compiler.reference.merged
import remex.client.compiler.reference.mutableEntries
import remex.client.compiler.reference.optional
import remex.client.compiler.reference.sameElements
import remex.client.compiler.reference.size
import remex.client.compiler.reference.text
import remex.client.compiler.reference.values
import remex.client.compiler.reference.withEntry
import remex.client.compiler.reference.withoutKey
import remex.client.compiler.reference.withoutKeys
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.IntReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.StringReference

/**
 * The operations of read-only maps, like Kotlin's `Map`, which keep the order of their entries.
 *
 * Keys are equal when their fields are, like models. `MutableMapOf` creates a map that the program
 * changes.
 */
public interface MapOperations {

    /**
     * Returns an empty read-only map, like Kotlin's `emptyMap`, whose keys and values have the
     * types of [key] and [value].
     */
    public fun <KT, K, VT, V> EmptyMap(
        @ElementAdapter key: Adapter<KT, K>,
        @ElementAdapter value: Adapter<VT, V>
    ): MapReference<K, V> = emptyMap(key, value)

    /**
     * Creates a read-only map of the pairs, like Kotlin's `mapOf`, as in `MapOf(Literal("a") To
     * Literal(1))`. A repeated key keeps its first place and its last value.
     */
    public fun <K, V> MapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MapReference<K, V> = mapOfEntries(listOf(first) + rest)

    /**
     * The number of entries, like Kotlin's `size`.
     */
    public val <K, V> MapReference<K, V>.Size: IntReference
        get() = impl.size

    /**
     * Tells whether the map holds no entry, like Kotlin's `isEmpty`.
     */
    public fun <K, V> MapReference<K, V>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(Literals.Literal(0))

    ///////////////////////////////////////////////////////////////////////////
    // Access
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the value of [key], or `null` when the map has no such key, like Kotlin's `get`.
     */
    public fun <K, V> MapReference<K, V>.Get(key: K): OptionalReference<V> = impl.lookup(key)

    /**
     * Returns the value of [key], or `null` when the map has no such key, as in `map[key]`.
     */
    public operator fun <K, V> MapReference<K, V>.get(key: K): OptionalReference<V> = Get(key)

    /**
     * Returns the value of [key], or [defaultValue] when the map has no such key, like Kotlin's
     * `getOrDefault`.
     */
    public fun <K, V> MapReference<K, V>.GetOrDefault(key: K, defaultValue: V): V =
        impl.lookup(key).optional.OrElse(defaultValue)

    /**
     * Tells whether the map holds [key], like Kotlin's `containsKey`.
     */
    public infix fun <K, V> MapReference<K, V>.ContainsKey(key: K): BooleanReference =
        impl.containsKey(key)

    /**
     * Tells whether the map holds [value], like Kotlin's `containsValue`.
     */
    public infix fun <K, V> MapReference<K, V>.ContainsValue(value: V): BooleanReference =
        impl.containsValue(value)

    /**
     * The keys of the map, like Kotlin's `keys`. It is a view, so later changes of the map reach
     * it.
     */
    public val <K, V> MapReference<K, V>.Keys: SetReference<K>
        get() = impl.keys()

    /**
     * The values of the map, like Kotlin's `values`. It is a view, so later changes of the map
     * reach it.
     */
    public val <K, V> MapReference<K, V>.Values: CollectionReference<V>
        get() = impl.values()

    /**
     * The entries of the map, like Kotlin's `entries`. It is a view, so later changes of the map
     * reach it.
     */
    public val <K, V> MapReference<K, V>.Entries: SetReference<Map.Entry<K, V>>
        get() = impl.entries()

    /**
     * The keys of the map, as a view that changes it, like Kotlin's `keys`. Removing a key removes
     * its entry. Adding to it throws an `UnsupportedOperationException`, like in Kotlin.
     */
    public val <K, V> MutableMapReference<K, V>.Keys: MutableSetReference<K>
        get() = impl.keys().let { it.mutableSet(it.operand) }

    /**
     * The values of the map, as a view that changes it, like Kotlin's `values`. Removing a value
     * removes its entry. Adding to it throws an `UnsupportedOperationException`, like in Kotlin.
     */
    public val <K, V> MutableMapReference<K, V>.Values: MutableCollectionReference<V>
        get() = impl.values().let { it.mutableView(it.operand) }

    /**
     * The entries of the map, as a view that changes it, like Kotlin's `entries`. Removing an entry
     * removes it from the map, and `SetValue` on an entry changes its value. Adding to it throws an
     * `UnsupportedOperationException`, like in Kotlin.
     */
    public val <K, V> MutableMapReference<K, V>.Entries:
        MutableSetReference<MutableEntryReference<K, V>>
        get() = impl.mutableEntries()

    ///////////////////////////////////////////////////////////////////////////
    // New maps
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns a new map with the entry of [pair], like Kotlin's `plus`. A present key keeps its
     * place and takes the new value.
     */
    public fun <K, V> MapReference<K, V>.Plus(pair: PairReference<K, V>): MapReference<K, V> =
        impl.withEntry(pair)

    /**
     * Returns a new map with the entry of [pair], as in `map + (key To value)`. A present key keeps
     * its place and takes the new value.
     */
    public operator fun <K, V> MapReference<K, V>.plus(
        pair: PairReference<K, V>
    ): MapReference<K, V> = Plus(pair)

    /**
     * Returns a new map of the entries, then those of [other], whose values win, like Kotlin's
     * `plus`.
     */
    public fun <K, V> MapReference<K, V>.Plus(other: MapReference<K, V>): MapReference<K, V> =
        impl.merged(other.impl)

    /**
     * Returns a new map of the entries, then those of [other], whose values win, as in `map +
     * other`.
     */
    public operator fun <K, V> MapReference<K, V>.plus(
        other: MapReference<K, V>
    ): MapReference<K, V> = Plus(other)

    /**
     * Returns a new map without the entry of [key], like Kotlin's `minus`.
     */
    public fun <K, V> MapReference<K, V>.Minus(key: K): MapReference<K, V> = impl.withoutKey(key)

    /**
     * Returns a new map without the entry of [key], as in `map - key`.
     */
    public operator fun <K, V> MapReference<K, V>.minus(key: K): MapReference<K, V> = Minus(key)

    /**
     * Returns a new map without the entries of [keys], like Kotlin's `minus`.
     */
    public fun <K, V> MapReference<K, V>.Minus(keys: CollectionReference<K>): MapReference<K, V> =
        impl.withoutKeys(keys.impl)

    /**
     * Returns a new map without the entries of [keys], as in `map - keys`.
     */
    public operator fun <K, V> MapReference<K, V>.minus(
        keys: CollectionReference<K>
    ): MapReference<K, V> = Minus(keys)

    ///////////////////////////////////////////////////////////////////////////
    // Text and equality
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the text of the map, like Kotlin's `toString`, as in `{a=1, b=2}`.
     */
    public fun <K, V> MapReference<K, V>.ToString(): StringReference = impl.text()

    /**
     * Tells whether this map equals [other], like Kotlin's `==`, with equal entries in any order.
     */
    public infix fun <K, V> MapReference<K, V>.Equals(other: MapReference<K, V>): BooleanReference =
        impl.sameElements(other.impl)

    /**
     * Tells whether this map differs from [other] in an entry.
     */
    public infix fun <K, V> MapReference<K, V>.NotEquals(
        other: MapReference<K, V>
    ): BooleanReference = impl.sameElements(other.impl).impl.Not()
}
