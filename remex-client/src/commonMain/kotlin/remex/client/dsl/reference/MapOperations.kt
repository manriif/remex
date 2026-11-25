@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.mutableEntries
import remex.reference.CollectionReference
import remex.client.adapter.ReferenceImportAdapter
import remex.client.compiler.reference.optional
import remex.client.compiler.reference.withoutKey
import remex.client.compiler.reference.withoutKeys
import remex.client.compiler.reference.withEntry
import remex.client.compiler.reference.merged
import remex.client.compiler.reference.entries
import remex.client.compiler.reference.emptyMap
import remex.client.compiler.reference.containsValue
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.containsKey
import remex.client.compiler.reference.lookup
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.keys
import remex.client.compiler.reference.mapOfEntries
import remex.client.compiler.reference.sameElements
import remex.client.compiler.reference.size
import remex.client.compiler.reference.text
import remex.client.compiler.reference.values
import remex.reference.BooleanReference
import remex.reference.IntReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SetReference
import remex.reference.StringReference

// A map, which programs read by key. Like Kotlin's Map, it is read-only and keeps the order of
// its entries. Keys are equal when every field is, like models.
public interface MapOperations {

    // Like Kotlin's emptyMap<K, V>(), the adapters giving the types of the keys and the values.
    public fun <KT, K, VT, V> EmptyMap(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>
    ): MapReference<K, V> = emptyMap(key, value)

    // Like Kotlin's mapOf. A repeated key keeps its first place and its last value.
    public fun <K, V> MapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MapReference<K, V> = mapOfEntries(listOf(first) + rest)

    public val <K, V> MapReference<K, V>.Size: IntReference
        get() = impl.size

    public fun <K, V> MapReference<K, V>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(LiteralScopeImpl.Literal(0))

    ///////////////////////////////////////////////////////////////////////////
    // Access
    ///////////////////////////////////////////////////////////////////////////

    // Null when the map has no such key, like Kotlin's get.
    public fun <K, V> MapReference<K, V>.Get(key: K): OptionalReference<V> = impl.lookup(key)

    public operator fun <K, V> MapReference<K, V>.get(key: K): OptionalReference<V> = Get(key)

    // The value of the key, or the default when the map has no such key.
    public fun <K, V> MapReference<K, V>.GetOrDefault(key: K, defaultValue: V): V =
        impl.lookup(key).optional.OrElse(defaultValue)

    public infix fun <K, V> MapReference<K, V>.ContainsKey(key: K): BooleanReference =
        impl.containsKey(key)

    public infix fun <K, V> MapReference<K, V>.ContainsValue(value: V): BooleanReference =
        impl.containsValue(value)

    // Views of the map, which later changes of the map reach, like Kotlin's.
    public val <K, V> MapReference<K, V>.Keys: SetReference<K>
        get() = impl.keys()

    public val <K, V> MapReference<K, V>.Values: CollectionReference<V>
        get() = impl.values()

    public val <K, V> MapReference<K, V>.Entries: SetReference<Map.Entry<K, V>>
        get() = impl.entries()

    // The views of a mutable map change it, removing a key removes its entry. Like Kotlin,
    // adding to them throws UnsupportedOperationException.
    public val <K, V> MutableMapReference<K, V>.Keys: MutableSetReference<K>
        get() = impl.keys().let { it.mutableSet(it.operand) }

    public val <K, V> MutableMapReference<K, V>.Values: MutableCollectionReference<V>
        get() = impl.values().let { it.mutableView(it.operand) }

    public val <K, V> MutableMapReference<K, V>.Entries:
        MutableSetReference<MutableEntryReference<K, V>>
        get() = impl.mutableEntries()

    ///////////////////////////////////////////////////////////////////////////
    // New maps
    ///////////////////////////////////////////////////////////////////////////

    // A present key keeps its place and takes the new value, like Kotlin's plus.
    public fun <K, V> MapReference<K, V>.Plus(pair: PairReference<K, V>): MapReference<K, V> =
        impl.withEntry(pair)

    public operator fun <K, V> MapReference<K, V>.plus(
        pair: PairReference<K, V>
    ): MapReference<K, V> = Plus(pair)

    public fun <K, V> MapReference<K, V>.Plus(other: MapReference<K, V>): MapReference<K, V> =
        impl.merged(other.impl)

    public operator fun <K, V> MapReference<K, V>.plus(
        other: MapReference<K, V>
    ): MapReference<K, V> = Plus(other)

    public fun <K, V> MapReference<K, V>.Minus(key: K): MapReference<K, V> = impl.withoutKey(key)

    public operator fun <K, V> MapReference<K, V>.minus(key: K): MapReference<K, V> = Minus(key)

    public fun <K, V> MapReference<K, V>.Minus(keys: CollectionReference<K>): MapReference<K, V> =
        impl.withoutKeys(keys.impl)

    public operator fun <K, V> MapReference<K, V>.minus(
        keys: CollectionReference<K>
    ): MapReference<K, V> = Minus(keys)

    ///////////////////////////////////////////////////////////////////////////
    // Text and equality
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's toString: {a=1, b=2}.
    public fun <K, V> MapReference<K, V>.ToString(): StringReference = impl.text()

    // Equal when they hold equal entries, in any order.
    public infix fun <K, V> MapReference<K, V>.Equals(other: MapReference<K, V>): BooleanReference =
        impl.sameElements(other.impl)

    public infix fun <K, V> MapReference<K, V>.NotEquals(
        other: MapReference<K, V>
    ): BooleanReference = impl.sameElements(other.impl).impl.Not()
}
