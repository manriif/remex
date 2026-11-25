@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.adapter.Mapper
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.impl
import remex.reference.BooleanReference
import remex.reference.CompositeReference
import remex.reference.IntReference
import remex.reference.StringReference

// A composite as programs hold it: its transfer, a builtin reference or the twin of a model.
public interface CompositeOperations {

    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.Equals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.Equals(other)

    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.NotEquals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.NotEquals(other)

    // The members of its transfer, like a data class.
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.ToString(): StringReference =
        impl.ToString()

    // The order of two values of a comparable type, like Kotlin's compareTo: an enum by its entry,
    // another composite by its value, which the server reads back from its transfer.
    public fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.CompareTo(
        other: CompositeReference<T, M>
    ): IntReference = impl.CompareTo(other)

    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.LessThan(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.LessThan(Zero)

    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.LessThanOrEqual(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.LessThanOrEqual(Zero)

    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.GreaterThan(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.GreaterThan(Zero)

    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.GreaterThanOrEqual(
        other: CompositeReference<T, M>
    ): BooleanReference where T : Comparable<T> =
        impl.CompareTo(other).impl.GreaterThanOrEqual(Zero)
}

private val Zero: IntReference
    get() = LiteralScopeImpl.Literal(0)
