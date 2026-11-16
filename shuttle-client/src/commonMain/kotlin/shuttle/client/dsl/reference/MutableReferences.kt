package shuttle.client.dsl.reference

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.CollectionReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.reference.SetReference

// A collection or a map a program changes, like Kotlin's MutableCollection, MutableList,
// MutableSet and MutableMap.
// Only programs create them, so they never cross to a model.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MutableCollectionReference<E> : CollectionReference<E>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MutableListReference<E> : ListReference<E>, MutableCollectionReference<E>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MutableSetReference<E> : SetReference<E>, MutableCollectionReference<E>

// Like Kotlin's MutableMap, not a collection.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MutableMapReference<K, V> : MapReference<K, V>

// An entry of the entries of a mutable map, like Kotlin's MutableEntry. Its value is read from
// the map, so it sees a value set later.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MutableEntryReference<K, V> : Map.Entry<K, V>

// The text a BuildString builder appends to, like Kotlin's StringBuilder.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface StringBuilderReference
