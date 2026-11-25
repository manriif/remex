@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.annotation.Suspending
import remex.client.compiler.reference.without
import remex.client.adapter.ReferenceImportAdapter
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.emptyList
import remex.client.compiler.reference.equalTo
import remex.client.compiler.reference.elementAt
import remex.client.compiler.reference.append
import remex.client.compiler.reference.concat
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.indexOf
import remex.client.compiler.reference.lastIndexOf
import remex.client.compiler.reference.listOfElements
import remex.client.compiler.reference.mutableSubList
import remex.client.compiler.reference.subList
import remex.client.compiler.reference.text
import remex.client.compiler.reference.toList
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.StringReference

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

    // A view, like Kotlin's subList of a mutable list: changing one changes the other.
    public fun <E> MutableListReference<E>.SubList(
        fromIndex: IntReference,
        toIndex: IntReference
    ): MutableListReference<E> = impl.mutableSubList(fromIndex, toIndex)

    public fun <E> ListReference<E>.Plus(other: CollectionReference<E>): ListReference<E> =
        impl.concat(other)

    public operator fun <E> ListReference<E>.plus(
        other: CollectionReference<E>
    ): ListReference<E> = Plus(other)

    public fun <E> ListReference<E>.Plus(element: E): ListReference<E> = impl.append(element)

    public operator fun <E> ListReference<E>.plus(element: E): ListReference<E> = Plus(element)

    // The elements without those of the other collection, or without the first occurrence of the
    // element, like Kotlin's minus.
    public fun <E> ListReference<E>.Minus(other: CollectionReference<E>): ListReference<E> =
        impl.without(other.impl)

    public operator fun <E> ListReference<E>.minus(
        other: CollectionReference<E>
    ): ListReference<E> = Minus(other)

    public fun <E> ListReference<E>.Minus(element: E): ListReference<E> =
        impl.without(element)

    public operator fun <E> ListReference<E>.minus(element: E): ListReference<E> = Minus(element)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    // Collects the flow to its end, like Kotlin's Flow.toList.
    @Suspending
    public fun <E> FlowReference<E>.ToList(): ListReference<E> = toList()

    // Like Kotlin's toString: [a, b].
    public fun <E> ListReference<E>.ToString(): StringReference = impl.text()

    // Equal when the elements are, in the same order.
    public infix fun <E> ListReference<E>.Equals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl)

    public infix fun <E> ListReference<E>.NotEquals(other: ListReference<E>): BooleanReference =
        impl.equalTo(other.impl).impl.Not()
}
