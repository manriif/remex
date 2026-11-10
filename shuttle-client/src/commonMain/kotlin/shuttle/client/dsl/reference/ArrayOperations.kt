@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.reference.PairReference
import shuttle.reference.CollectionReference
import shuttle.client.compiler.reference.shuffled
import shuttle.client.compiler.reference.dropLast
import shuttle.client.compiler.reference.drop
import shuttle.client.compiler.reference.takeLast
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
import shuttle.reference.BuiltinReference
import shuttle.reference.OptionalReference
import shuttle.client.compiler.reference.sorted
import shuttle.client.compiler.reference.reversed
import shuttle.client.compiler.reference.view
import shuttle.client.compiler.reference.lastOrNull
import shuttle.client.compiler.reference.firstOrNull
import shuttle.client.compiler.reference.last
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.getOrNull
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.copy
import shuttle.client.compiler.reference.elementAt
import shuttle.client.compiler.reference.equalTo
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.indexOf
import shuttle.client.compiler.reference.lastIndexOf
import shuttle.client.compiler.reference.size
import shuttle.client.compiler.reference.text
import shuttle.client.compiler.reference.toSet
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference

// An array, which programs create and change in a block, like a Kotlin array. Like Kotlin, ToList
// copies it.
public interface ArrayOperations {

    public val <E> ArrayReference<E>.Size: IntReference
        get() = impl.size

    public fun <E> ArrayReference<E>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(LiteralScopeImpl.Literal(0))

    public fun <E> ArrayReference<E>.IsNotEmpty(): BooleanReference =
        impl.size.impl.NotEquals(LiteralScopeImpl.Literal(0))

    public val <E> ArrayReference<E>.LastIndex: IntReference
        get() = impl.size.impl.Minus(LiteralScopeImpl.Literal(1))

    public fun <E> ArrayReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    public operator fun <E> ArrayReference<E>.get(index: IntReference): E = Get(index)

    public fun <E> ArrayReference<E>.Get(index: Int): E =
        impl.elementAt(LiteralScopeImpl.Literal(index))

    public operator fun <E> ArrayReference<E>.get(index: Int): E = Get(index)

    public fun <E> ArrayReference<E>.GetOrNull(index: IntReference): OptionalReference<E> =
        impl.getOrNull(index)

    // Like Kotlin, an empty array throws NoSuchElementException.
    public fun <E> ArrayReference<E>.First(): E = impl.first()

    public fun <E> ArrayReference<E>.Last(): E = impl.last()

    public fun <E> ArrayReference<E>.FirstOrNull(): OptionalReference<E> = impl.firstOrNull()

    public fun <E> ArrayReference<E>.LastOrNull(): OptionalReference<E> = impl.lastOrNull()

    public fun <E> ArrayReference<E>.Any(): BooleanReference = IsNotEmpty()

    public fun <E> ArrayReference<E>.None(): BooleanReference = IsEmpty()

    public fun <E> ArrayReference<E>.Count(): IntReference = Size

    // Elements are equal when every field is, like models.
    public infix fun <E> ArrayReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    public infix fun <E> ArrayReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)

    public fun <B : BuiltinReference<B>> ArrayReference<B>.MaxOrNull(): OptionalReference<B> =
        impl.bestOrNull(max = true)

    public fun <B : BuiltinReference<B>> ArrayReference<B>.MinOrNull(): OptionalReference<B> =
        impl.bestOrNull(max = false)

    public fun <E> ArrayReference<E>.Random(): E = impl.random()

    public fun <E> ArrayReference<E>.IndexOf(element: E): IntReference = impl.indexOf(element)

    public fun <E> ArrayReference<E>.LastIndexOf(element: E): IntReference =
        impl.lastIndexOf(element)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> ArrayReference<E>.ToList(): ListReference<E> = impl.copy()

    // The elements as a list, which later writes of the array reach, like Kotlin's asList.
    public fun <E> ArrayReference<E>.AsList(): ListReference<E> = impl.view()

    public fun <E> ArrayReference<E>.Distinct(): ListReference<E> = impl.distinct()

    public infix fun <E> ArrayReference<E>.Intersect(
        other: CollectionReference<E>
    ): SetReference<E> = impl.intersect(other.impl)

    public infix fun <E> ArrayReference<E>.Union(other: CollectionReference<E>): SetReference<E> =
        impl.unionOf(other.impl)

    public infix fun <E> ArrayReference<E>.Subtract(
        other: CollectionReference<E>
    ): SetReference<E> = impl.subtract(other.impl)

    public infix fun <E, R> ArrayReference<E>.Zip(
        other: CollectionReference<R>
    ): ListReference<PairReference<E, R>> = impl.zip(other.impl)

    public fun <E> ArrayReference<E>.Chunked(size: IntReference): ListReference<ListReference<E>> =
        impl.chunked(size)

    public fun <E> ArrayReference<E>.Windowed(
        size: IntReference,
        step: IntReference = LiteralScopeImpl.Literal(1),
        partialWindows: BooleanReference = LiteralScopeImpl.Literal(false)
    ): ListReference<ListReference<E>> = impl.windowed(size, step, partialWindows)

    public fun <E> ArrayReference<E>.Take(count: IntReference): ListReference<E> = impl.take(count)

    public fun <E> ArrayReference<E>.TakeLast(count: IntReference): ListReference<E> =
        impl.takeLast(count)

    public fun <E> ArrayReference<E>.Drop(count: IntReference): ListReference<E> = impl.drop(count)

    public fun <E> ArrayReference<E>.DropLast(count: IntReference): ListReference<E> =
        impl.dropLast(count)

    public fun <E> ArrayReference<E>.Shuffled(): ListReference<E> = impl.shuffled()

    // New lists, like Kotlin's. Sorting by a lambda, or in place, runs in a block.
    public fun <E> ArrayReference<E>.Reversed(): ListReference<E> = impl.reversed()

    public fun <B : BuiltinReference<B>> ArrayReference<B>.Sorted(): ListReference<B> =
        impl.sorted(descending = false)

    public fun <B : BuiltinReference<B>> ArrayReference<B>.SortedDescending(): ListReference<B> =
        impl.sorted(descending = true)

    public fun <E> ArrayReference<E>.ToSet(): SetReference<E> = impl.toSet()

    // The elements as a flow, read as they are when collected.
    public fun <E> ArrayReference<E>.AsFlow(): FlowReference<E> = impl.asFlow()

    // Like Kotlin's contentToString: [a, b].
    public fun <E> ArrayReference<E>.ContentToString(): StringReference = impl.text()

    public infix fun <E> ArrayReference<E>.ContentEquals(
        other: ArrayReference<E>
    ): BooleanReference = impl.equalTo(other.impl)
}
