@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.reference.emptyList
import shuttle.client.compiler.reference.excluding
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.including
import shuttle.client.compiler.reference.listOfElements
import shuttle.client.compiler.reference.sameElements
import shuttle.client.compiler.reference.text
import shuttle.client.compiler.reference.toSet
import shuttle.client.compiler.reference.union
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.SetReference
import shuttle.reference.StringReference

// A set, its elements distinct, in order of first insertion. Like Kotlin's Set, it is read-only.
// A mutable set changes in a block.
public interface SetOperations {

    // Like Kotlin's setOf, the distinct elements in order.
    public fun <E> SetOf(first: E, vararg rest: E): SetReference<E> =
        listOfElements(first, rest.toList()).impl.toSet()

    // Like Kotlin's emptySet<T>(), the adapter giving the type of the elements.
    public fun <T, E> EmptySet(adapter: ReferenceImportAdapter<T, E>): SetReference<E> =
        emptyList(adapter).let { it.set(it.operand) }

    ///////////////////////////////////////////////////////////////////////////
    // Sets
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> SetReference<E>.Plus(other: CollectionReference<E>): SetReference<E> =
        impl.union(other.impl)

    public operator fun <E> SetReference<E>.plus(
        other: CollectionReference<E>
    ): SetReference<E> = Plus(other)

    public fun <E> SetReference<E>.Plus(element: E): SetReference<E> = impl.including(element)

    public operator fun <E> SetReference<E>.plus(element: E): SetReference<E> = Plus(element)

    public fun <E> SetReference<E>.Minus(other: CollectionReference<E>): SetReference<E> =
        impl.excluding(other.impl)

    public operator fun <E> SetReference<E>.minus(
        other: CollectionReference<E>
    ): SetReference<E> = Minus(other)

    public fun <E> SetReference<E>.Minus(element: E): SetReference<E> = impl.excluding(element)

    public operator fun <E> SetReference<E>.minus(element: E): SetReference<E> = Minus(element)

    ///////////////////////////////////////////////////////////////////////////
    // Text and equality
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin's toString: [a, b].
    public fun <E> SetReference<E>.ToString(): StringReference = impl.text()

    // Equal when they hold equal elements, in any order.
    public infix fun <E> SetReference<E>.Equals(other: SetReference<E>): BooleanReference =
        impl.sameElements(other.impl)

    public infix fun <E> SetReference<E>.NotEquals(other: SetReference<E>): BooleanReference =
        impl.sameElements(other.impl).impl.Not()
}
