package remex.client.dsl.reference

import remex.annotation.RemexGeneratedApi
import remex.reference.CollectionReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.SetReference

/**
 * A collection that a program changes, like Kotlin's `MutableCollection`.
 *
 * Only programs create mutable collections, with functions like `MutableListOf`, so a model never
 * holds one. A function that takes a read-only collection takes a mutable one too.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableCollectionReference<E> : CollectionReference<E>

/**
 * A list that a program changes, like Kotlin's `MutableList`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableListReference<E> : ListReference<E>, MutableCollectionReference<E>

/**
 * A set that a program changes, like Kotlin's `MutableSet`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableSetReference<E> : SetReference<E>, MutableCollectionReference<E>

/**
 * A map that a program changes, like Kotlin's `MutableMap`. Like in Kotlin, it is not a collection.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableMapReference<K, V> : MapReference<K, V>

/**
 * An entry of a mutable map, like Kotlin's `MutableEntry`, whose `SetValue` changes the map. Its
 * value is read from the map, so it sees a value set later.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MutableEntryReference<K, V> : Map.Entry<K, V>

/**
 * The text that a `BuildString` builder appends to, like a Kotlin `StringBuilder`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface StringBuilderReference
