@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.emptyList
import shuttle.client.compiler.reference.equalTo
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.firstOrNull
import shuttle.client.compiler.reference.elementAt
import shuttle.client.compiler.reference.append
import shuttle.client.compiler.reference.concat
import shuttle.client.compiler.reference.getOrNull
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.indexOf
import shuttle.client.compiler.reference.last
import shuttle.client.compiler.reference.lastIndexOf
import shuttle.client.compiler.reference.lastOrNull
import shuttle.client.compiler.reference.listOfElements
import shuttle.client.compiler.reference.reversed
import shuttle.client.compiler.reference.subList
import shuttle.client.compiler.reference.text
import shuttle.client.compiler.reference.toList
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

// A list, which programs read in any order. Like Kotlin's List, it is read-only.
// A mutable list changes in a block.
public interface ListOperations {

    // Like Kotlin's listOf, the elements in order.
    public fun <E> ListOf(first: E, vararg rest: E): ListReference<E> =
        listOfElements(first, rest.toList())

    // Like Kotlin's emptyList<T>(), the adapter giving the type of the elements.
    public fun <T, E> EmptyList(adapter: ReferenceImportAdapter<T, E>): ListReference<E> =
        emptyList(adapter)

    ///////////////////////////////////////////////////////////////////////////
    // Access
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> ListReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    public operator fun <E> ListReference<E>.get(index: IntReference): E = Get(index)

    public fun <E> ListReference<E>.Get(index: Int): E =
        impl.elementAt(LiteralScopeImpl.Literal(index))

    public operator fun <E> ListReference<E>.get(index: Int): E = Get(index)

    public fun <E> ListReference<E>.GetOrNull(index: IntReference): OptionalReference<E> =
        impl.getOrNull(index)

    public fun <E> ListReference<E>.First(): E = impl.first()

    public fun <E> ListReference<E>.Last(): E = impl.last()

    public fun <E> ListReference<E>.FirstOrNull(): OptionalReference<E> = impl.firstOrNull()

    public fun <E> ListReference<E>.LastOrNull(): OptionalReference<E> = impl.lastOrNull()

    ///////////////////////////////////////////////////////////////////////////
    // Search
    ///////////////////////////////////////////////////////////////////////////

    // Elements are equal when every field is, like models.
    public fun <E> ListReference<E>.IndexOf(element: E): IntReference = impl.indexOf(element)

    public fun <E> ListReference<E>.LastIndexOf(element: E): IntReference =
        impl.lastIndexOf(element)

    ///////////////////////////////////////////////////////////////////////////
    // Lists
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> ListReference<E>.SubList(
        fromIndex: IntReference,
        toIndex: IntReference
    ): ListReference<E> = impl.subList(fromIndex, toIndex)

    public fun <E> ListReference<E>.Plus(other: CollectionReference<E>): ListReference<E> =
        impl.concat(other)

    public operator fun <E> ListReference<E>.plus(
        other: CollectionReference<E>
    ): ListReference<E> = Plus(other)

    public fun <E> ListReference<E>.Plus(element: E): ListReference<E> = impl.append(element)

    public operator fun <E> ListReference<E>.plus(element: E): ListReference<E> = Plus(element)

    public fun <E> ListReference<E>.Reversed(): ListReference<E> = impl.reversed()

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    // Collects the flow to its end, like Kotlin's Flow.toList.
    public fun <E> FlowReference<E>.ToList(): ListReference<E> = toList()

    // Like Kotlin's toString: [a, b].
    public fun <E> ListReference<E>.ToString(): StringReference = impl.text()

    // Equal when the elements are, in the same order.
    public infix fun <E> ListReference<E>.Equals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl)

    public infix fun <E> ListReference<E>.NotEquals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl).impl.Not()
}
