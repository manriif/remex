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
package remex.reference

import remex.adapter.EnumMapper
import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.annotation.RemexGeneratedApi

/**
 * A value as an invocable, a program or a function, holds it. The client gives programs its API.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Reference

/**
 * A reference to a value of the Kotlin type [T], like an [IntReference] holds an `Int`.
 *
 * A key of an order is a `TypedReference<Comparable<*>>`, so a comparable builtin, a composite
 * of a comparable type and the twin of a comparable model order alike, and a value that Kotlin
 * does not order is no key.
 *
 * @param T the Kotlin type of the value
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface TypedReference<out T> : Reference

/**
 * A reference to a nullable value of any kind: a builtin, a model, a composite or a resource.
 *
 * A non-null value is an optional of itself, so it fills a nullable field as it is.
 *
 * @param T the reference to the value when it is present
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface OptionalReference<out T> : Reference

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a builtin value: a `Boolean`, a number, a `Char`, a `String` or a `ByteArray`.
 *
 * @param B the type of the reference itself
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface BuiltinReference<B : BuiltinReference<B>> : OptionalReference<B>

/**
 * A reference to a builtin with an order, like Kotlin's `Comparable`: every builtin but a
 * `ByteArray`.
 *
 * @param C the type of the reference itself
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ComparableReference<C : ComparableReference<C>> : BuiltinReference<C>

/**
 * A reference to a number: a `Byte`, a `Short`, an `Int`, a `Long`, a `Float` or a `Double`.
 *
 * @param N the type of the reference itself
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface NumberReference<N : NumberReference<N>> : ComparableReference<N>

/**
 * A reference to a `Boolean`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface BooleanReference : ComparableReference<BooleanReference>, TypedReference<Boolean>

/**
 * A reference to a `Byte`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ByteReference : NumberReference<ByteReference>, TypedReference<Byte>

/**
 * A reference to a `Short`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ShortReference : NumberReference<ShortReference>, TypedReference<Short>

/**
 * A reference to an `Int`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface IntReference : NumberReference<IntReference>, TypedReference<Int>

/**
 * A reference to a `Long`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface LongReference : NumberReference<LongReference>, TypedReference<Long>

/**
 * A reference to a `Float`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FloatReference : NumberReference<FloatReference>, TypedReference<Float>

/**
 * A reference to a `Double`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface DoubleReference : NumberReference<DoubleReference>, TypedReference<Double>

/**
 * A reference to a `Char`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CharReference : ComparableReference<CharReference>, TypedReference<Char>

/**
 * A reference to a `String`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface StringReference : ComparableReference<StringReference>, TypedReference<String>

/**
 * A reference to a `ByteArray`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ByteArrayReference : BuiltinReference<ByteArrayReference>

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a cold flow of elements [E].
 *
 * It is its own optional, so it fills a nullable field as it is.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FlowReference<out E> : OptionalReference<FlowReference<E>>

/**
 * A reference to a flow collector that takes elements [E].
 *
 * It is its own optional, so it fills a nullable field as it is. Its type is exact, unlike a Kotlin
 * `FlowCollector`: the client reads its elements with the layout of its declaration, so a collector
 * of `String?` cannot take the place of one of `String`.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FlowCollectorReference<E> : OptionalReference<FlowCollectorReference<E>>

/**
 * A reference to a callback of the client that an input holds, like `suspend (String) -> Boolean`.
 * Programs pass it on to the functions that take it.
 *
 * Its type is exact, unlike a Kotlin function type: the client reads the values of a call and
 * writes its result with the layout of its declaration, so a callback taking a `User?` cannot take
 * the place of one taking a `User`.
 *
 * @param F the function type of the callback
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ClientCallbackReference<F> : OptionalReference<ClientCallbackReference<F>>

///////////////////////////////////////////////////////////////////////////
// Collection
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a collection of elements [E]. A collection travels whole, so programs read any
 * element at any time.
 *
 * Like Kotlin's `Collection`, it is the parent of lists and sets, not of arrays.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CollectionReference<out E> : Reference

/**
 * A reference to a list of elements [E].
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ListReference<out E> : CollectionReference<E>, OptionalReference<ListReference<E>>

/**
 * A reference to a set of elements [E].
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface SetReference<out E> : CollectionReference<E>, OptionalReference<SetReference<E>>

/**
 * A reference to a map of keys [K] to values [V]. A map travels whole, as its entries, each a key
 * then a value.
 *
 * Like Kotlin's `Map`, it is not a collection.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface MapReference<K, out V> : OptionalReference<MapReference<K, V>>

/**
 * A reference to an array of elements [E], which is mutable as in Kotlin.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ArrayReference<E> : OptionalReference<ArrayReference<E>>

///////////////////////////////////////////////////////////////////////////
// Tuple
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a pair, like Kotlin's `Pair`. It travels as the leaves of each part, in order.
 *
 * It is its own optional, like a twin, so a nullable one travels behind a presence leaf.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface PairReference<out A, out B> : OptionalReference<PairReference<A, B>>

/**
 * A reference to a triple, like Kotlin's `Triple`. It travels like a [PairReference].
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface TripleReference<out A, out B, out C> :
    OptionalReference<TripleReference<A, B, C>>

///////////////////////////////////////////////////////////////////////////
// Handle
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to an object that the server owns, typed by its handle marker [T]. It never leaves
 * the server.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface HandleReference<out T> : OptionalReference<HandleReference<T>>

/**
 * A reference to a resource that the server keeps, typed by its resource marker [T].
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ResourceReference<out T> : OptionalReference<ResourceReference<T>>

///////////////////////////////////////////////////////////////////////////
// Sealed
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a value of a sealed hierarchy, of any of its cases.
 *
 * It is covariant like the hierarchy, so a case fills a field of any sealed class above it. A
 * nullable one holds `null`, like a `SqlValue?`, so `null` fills only a nullable one.
 *
 * @param M the type of the sealed class
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface SealedReference<out M> : Reference

///////////////////////////////////////////////////////////////////////////
// Composite
///////////////////////////////////////////////////////////////////////////

/**
 * A reference to a composite in its transfer form.
 *
 * The mapper of its hierarchy is part of its type, so a reference to a subtype is one to its
 * supertype, like a Kotlin value.
 *
 * @param T the type of the composite
 * @param M the type of the mapper of its hierarchy
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CompositeReference<out T, M : Mapper<*, *>> :
    OptionalReference<CompositeReference<T, M>>,
    TypedReference<T>

/**
 * A reference to an enum that no composite maps, which crosses as the position of its entry.
 */
public typealias EnumReference<E> = CompositeReference<E, EnumMapper<E>>

/**
 * A reference to an object of a sealed hierarchy whose cases are all objects, which crosses as its
 * position.
 */
public typealias SealedObjectReference<T> = CompositeReference<T, SealedObjectMapper<T & Any>>
