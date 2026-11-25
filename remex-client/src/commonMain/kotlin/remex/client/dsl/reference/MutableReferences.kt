package remex.client.dsl.reference

import remex.annotation.RemexGeneratedApi
import remex.reference.CollectionReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.SetReference

// A collection or a map a program changes, like Kotlin's MutableCollection, MutableList,
// MutableSet and MutableMap.
// Only programs create them, so they never cross to a model.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableCollectionReference<E> : CollectionReference<E>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableListReference<E> : ListReference<E>, MutableCollectionReference<E>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableSetReference<E> : SetReference<E>, MutableCollectionReference<E>

// Like Kotlin's MutableMap, not a collection.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableMapReference<K, V> : MapReference<K, V>

// An entry of the entries of a mutable map, like Kotlin's MutableEntry. Its value is read from
// the map, so it sees a value set later.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableEntryReference<K, V> : Map.Entry<K, V>

// The text a BuildString builder appends to, like Kotlin's StringBuilder.
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface StringBuilderReference
