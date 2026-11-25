@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.containsAll
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.contains
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.size
import shuttle.reference.BooleanReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference

// What lists and sets share, like Kotlin's Collection. ToString and Equals stay on each kind,
// which an optional also has.
public interface CollectionOperations {

    public val <E> CollectionReference<E>.Size: IntReference
        get() = impl.size

    public fun <E> CollectionReference<E>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(LiteralScopeImpl.Literal(0))

    // Elements are equal when every field is, like models.
    public infix fun <E> CollectionReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    public infix fun <E> CollectionReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // New collections
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Sorting
    ///////////////////////////////////////////////////////////////////////////

}
