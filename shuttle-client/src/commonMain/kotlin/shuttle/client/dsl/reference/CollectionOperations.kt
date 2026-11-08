@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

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

    // Elements are equal when every field is, like models.
    public infix fun <E> CollectionReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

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
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

    // A new list in natural order, like Kotlin's sorted. Sorting by a lambda runs in a block.
    public fun <B : BuiltinReference<B>> CollectionReference<B>.Sorted(): ListReference<B> =
        impl.sorted(descending = false)

    public fun <B : BuiltinReference<B>> CollectionReference<B>.SortedDescending(
    ): ListReference<B> = impl.sorted(descending = true)
}
