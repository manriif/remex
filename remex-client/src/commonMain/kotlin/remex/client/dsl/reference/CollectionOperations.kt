@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.containsAll
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.size
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.IntReference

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
