@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.containsAll
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.size
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.IntReference

/**
 * The operations that lists and sets share, like Kotlin's `Collection`.
 *
 * The stdlib adds the other functions of the Kotlin collections, like `Map` and `Sum`.
 */
public interface CollectionOperations {

    /**
     * The number of elements, like Kotlin's `size`.
     */
    public val <E> CollectionReference<E>.Size: IntReference
        get() = impl.size

    /**
     * Tells whether the collection has no element, like Kotlin's `isEmpty`.
     */
    public fun <E> CollectionReference<E>.IsEmpty(): BooleanReference =
        impl.size.impl.Equals(Literals.Literal(0))

    /**
     * Tells whether the collection holds [element], like Kotlin's `contains`. Models are equal when
     * their fields are.
     */
    public infix fun <E> CollectionReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    /**
     * Tells whether the collection holds every element of [elements], like Kotlin's `containsAll`.
     */
    public infix fun <E> CollectionReference<E>.ContainsAll(
        elements: CollectionReference<E>
    ): BooleanReference = impl.containsAll(elements.impl)
}
