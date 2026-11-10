@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.shuffled
import shuttle.client.compiler.reference.drop
import shuttle.client.compiler.reference.take
import shuttle.client.compiler.reference.windowed
import shuttle.client.compiler.reference.chunked
import shuttle.client.compiler.reference.zip
import shuttle.client.compiler.reference.subtract
import shuttle.client.compiler.reference.unionOf
import shuttle.client.compiler.reference.intersect
import shuttle.client.compiler.reference.distinct
import shuttle.client.compiler.reference.random
import shuttle.client.compiler.reference.bestOrNull
import shuttle.client.compiler.reference.containsAll
import shuttle.reference.PairReference
import shuttle.reference.MapReference
import shuttle.reference.OptionalReference
import shuttle.client.compiler.reference.toMap
import shuttle.client.compiler.reference.lastOrNull
import shuttle.client.compiler.reference.firstOrNull
import shuttle.client.compiler.reference.last
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.copy
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.size
import shuttle.client.compiler.reference.sorted
import shuttle.client.compiler.reference.toSet
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.CollectionReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.SetReference

// What lists and sets share, like Kotlin's Collection. ToString and Equals stay on each kind,
// which an optional also has.
public interface CollectionOperations {

    public val <E> CollectionReference<E>.Size: IntReference
        get() = impl.size

    public fun <E> CollectionReference<E>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(LiteralScopeImpl.Literal(0))

    public fun <E> CollectionReference<E>.IsNotEmpty(): BooleanReference =
        impl.size.impl.NotEquals(LiteralScopeImpl.Literal(0))

    // Like Kotlin's any(), none() and count() without a predicate.
    public fun <E> CollectionReference<E>.Any(): BooleanReference = IsNotEmpty()

    public fun <E> CollectionReference<E>.None(): BooleanReference = IsEmpty()

    public fun <E> CollectionReference<E>.Count(): IntReference = Size

    // Elements are equal when every field is, like models.
    public infix fun <E> CollectionReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    public infix fun <E> CollectionReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)

    // The first greatest or least element, or null when there is none.
    public fun <B : BuiltinReference<B>> CollectionReference<B>.MaxOrNull(): OptionalReference<B> =
        impl.bestOrNull(max = true)

    public fun <B : BuiltinReference<B>> CollectionReference<B>.MinOrNull(): OptionalReference<B> =
        impl.bestOrNull(max = false)

    // An empty collection throws NoSuchElementException, like Kotlin.
    public fun <E> CollectionReference<E>.Random(): E = impl.random()

    // Like Kotlin, an empty collection throws NoSuchElementException.
    public fun <E> CollectionReference<E>.First(): E = impl.first()

    public fun <E> CollectionReference<E>.Last(): E = impl.last()

    public fun <E> CollectionReference<E>.FirstOrNull(): OptionalReference<E> = impl.firstOrNull()

    public fun <E> CollectionReference<E>.LastOrNull(): OptionalReference<E> = impl.lastOrNull()

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    // A copy, which later changes of a mutable collection do not reach.
    public fun <E> CollectionReference<E>.ToList(): ListReference<E> = impl.copy()

    // The distinct elements, in order of first occurrence.
    public fun <E> CollectionReference<E>.ToSet(): SetReference<E> = impl.toSet()

    // The same elements, read as a flow, for a function taking one.
    public fun <E> CollectionReference<E>.AsFlow(): FlowReference<E> = impl.asFlow()

    ///////////////////////////////////////////////////////////////////////////
    // New collections
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> CollectionReference<E>.Distinct(): ListReference<E> = impl.distinct()

    // New sets, like Kotlin's intersect, union and subtract.
    public infix fun <E> CollectionReference<E>.Intersect(
        other: CollectionReference<E>
    ): SetReference<E> = impl.intersect(other.impl)

    public infix fun <E> CollectionReference<E>.Union(
        other: CollectionReference<E>
    ): SetReference<E> = impl.unionOf(other.impl)

    public infix fun <E> CollectionReference<E>.Subtract(
        other: CollectionReference<E>
    ): SetReference<E> = impl.subtract(other.impl)

    // Pairs of the elements at the same index, as long as the shorter collection.
    public infix fun <E, R> CollectionReference<E>.Zip(
        other: CollectionReference<R>
    ): ListReference<PairReference<E, R>> = impl.zip(other.impl)

    // Lists of the size, the last one maybe shorter.
    public fun <E> CollectionReference<E>.Chunked(
        size: IntReference
    ): ListReference<ListReference<E>> = impl.chunked(size)

    public fun <E> CollectionReference<E>.Windowed(
        size: IntReference,
        step: IntReference = LiteralScopeImpl.Literal(1),
        partialWindows: BooleanReference = LiteralScopeImpl.Literal(false)
    ): ListReference<ListReference<E>> = impl.windowed(size, step, partialWindows)

    public fun <E> CollectionReference<E>.Take(count: IntReference): ListReference<E> =
        impl.take(count)

    public fun <E> CollectionReference<E>.Drop(count: IntReference): ListReference<E> =
        impl.drop(count)

    public fun <E> CollectionReference<E>.Shuffled(): ListReference<E> = impl.shuffled()

    // Like Kotlin's toMap. A repeated key keeps its first place and its last value.
    public fun <K, V> CollectionReference<PairReference<K, V>>.ToMap(): MapReference<K, V> =
        impl.toMap()

    ///////////////////////////////////////////////////////////////////////////
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

    // A new list in natural order, like Kotlin's sorted. Sorting by a lambda runs in a block.
    public fun <B : BuiltinReference<B>> CollectionReference<B>.Sorted(): ListReference<B> =
        impl.sorted(descending = false)

    public fun <B : BuiltinReference<B>> CollectionReference<B>.SortedDescending(
    ): ListReference<B> = impl.sorted(descending = true)
}
