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
