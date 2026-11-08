@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.lookup
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.keys
import shuttle.client.compiler.reference.mapOfEntries
import shuttle.client.compiler.reference.optional
import shuttle.client.compiler.reference.sameElements
import shuttle.client.compiler.reference.size
import shuttle.client.compiler.reference.text
import shuttle.client.compiler.reference.values
import shuttle.reference.BooleanReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.OptionalReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference

// A map, which programs read by key. Like Kotlin's Map, it is read-only and keeps the order of
// its entries. Keys are equal when every field is, like models.
public interface MapOperations {

    // Like Kotlin's mapOf. A repeated key keeps its first place and its last value.
    public fun <K, V> MapOf(first: Pair<K, V>, vararg rest: Pair<K, V>): MapReference<K, V> =
        mapOfEntries(listOf(first) + rest)

    public val <K, V> MapReference<K, V>.Size: IntReference
        get() = impl.size

    public fun <K, V> MapReference<K, V>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(LiteralScopeImpl.Literal(0))

    public fun <K, V> MapReference<K, V>.IsNotEmpty(): BooleanReference =
        impl.size.impl.NotEquals(LiteralScopeImpl.Literal(0))

    ///////////////////////////////////////////////////////////////////////////
    // Access
    ///////////////////////////////////////////////////////////////////////////

    // Null when the map has no such key, like Kotlin's get.
    public fun <K, V> MapReference<K, V>.Get(key: K): OptionalReference<V> = impl.lookup(key)

    public operator fun <K, V> MapReference<K, V>.get(key: K): OptionalReference<V> = Get(key)

    public infix fun <K, V> MapReference<K, V>.ContainsKey(key: K): BooleanReference =
        impl.lookup(key).optional.IsNotNull()

    // New collections, which later changes of the map do not reach.
    public val <K, V> MapReference<K, V>.Keys: SetReference<K>
        get() = impl.keys()

    public val <K, V> MapReference<K, V>.Values: ListReference<V>
        get() = impl.values()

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
