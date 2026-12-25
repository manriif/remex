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
