@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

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

    public fun <E> ArrayReference<E>.Get(index: IntReference): E = impl.elementAt(index)

    public operator fun <E> ArrayReference<E>.get(index: IntReference): E = Get(index)

    public fun <E> ArrayReference<E>.Get(index: Int): E =
        impl.elementAt(LiteralScopeImpl.Literal(index))

    public operator fun <E> ArrayReference<E>.get(index: Int): E = Get(index)

    // Elements are equal when every field is, like models.
    public infix fun <E> ArrayReference<E>.Contains(element: E): BooleanReference =
        impl.contains(element)

    public fun <E> ArrayReference<E>.IndexOf(element: E): IntReference = impl.indexOf(element)

    public fun <E> ArrayReference<E>.LastIndexOf(element: E): IntReference =
        impl.lastIndexOf(element)

    ///////////////////////////////////////////////////////////////////////////
    // Conversions
    ///////////////////////////////////////////////////////////////////////////

    public fun <E> ArrayReference<E>.ToList(): ListReference<E> = impl.copy()

    public fun <E> ArrayReference<E>.ToSet(): SetReference<E> = impl.toSet()

    // The elements as a flow, read as they are when collected.
    public fun <E> ArrayReference<E>.AsFlow(): FlowReference<E> = impl.asFlow()

    // Like Kotlin's contentToString: [a, b].
    public fun <E> ArrayReference<E>.ContentToString(): StringReference = impl.text()

    public infix fun <E> ArrayReference<E>.ContentEquals(
        other: ArrayReference<E>
    ): BooleanReference = impl.equalTo(other.impl)
}
