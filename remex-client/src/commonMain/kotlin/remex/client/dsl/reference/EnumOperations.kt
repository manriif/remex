@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.client.compiler.reference.ordinal
import remex.client.dsl.enumLiteral
import remex.reference.BooleanReference
import remex.reference.EnumReference
import remex.reference.IntReference

/**
 * The operations of the values of an enum that no composite maps.
 *
 * A program holds such a value as the position of its entry, like Kotlin's `ordinal`.
 */
public interface EnumOperations {

    /**
     * The position of the entry in its enum, like Kotlin's `ordinal`.
     */
    public val <E : Enum<E>> EnumReference<E>.Ordinal: IntReference
        get() = ordinal

    /**
     * Tells whether this value is [entry], like Kotlin's `==`, as in `If(level Is Level.High) { ...
     * }`.
     */
    public infix fun <E : Enum<E>> EnumReference<E>.Is(entry: E): BooleanReference =
        impl.Equals(enumLiteral(entry))
}
