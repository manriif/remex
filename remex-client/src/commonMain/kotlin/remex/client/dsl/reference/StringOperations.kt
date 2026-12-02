@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.reference.BooleanReference
import remex.reference.CharReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference

/**
 * The operations of strings in programs, like the members of Kotlin's `String`.
 *
 * The stdlib adds the other functions of Kotlin strings, like `Trim`, `Split` and `Contains`.
 */
public interface StringOperations {

    /**
     * The number of characters, like Kotlin's `length`.
     */
    public val StringReference.Length: IntReference
        get() = impl.Length

    /**
     * Returns the character at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun StringReference.Get(index: IntReference): CharReference = impl.Get(index)

    /**
     * Returns the character at [index], as in `text[index]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun StringReference.get(index: IntReference): CharReference = Get(index)

    /**
     * Returns the character at [index], like Kotlin's `get`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public fun StringReference.Get(index: Int): CharReference = impl.Get(index)

    /**
     * Returns the character at [index], as in `text[0]`.
     *
     * @throws IndexOutOfBoundsException if the index is out of bounds
     */
    public operator fun StringReference.get(index: Int): CharReference = Get(index)

    /**
     * Returns this string followed by the text of [other], like Kotlin's `plus`. [other] can be a
     * value of any type, like a number.
     */
    public fun StringReference.Plus(other: OptionalReference<*>): StringReference = impl.Plus(other)

    /**
     * Returns this string followed by the text of [other], as in `text + count`. [other] can be a
     * value of any type, like a number.
     */
    public operator fun StringReference.plus(other: OptionalReference<*>): StringReference =
        Plus(other)

    /**
     * Returns this string followed by the Kotlin text [other], like Kotlin's `plus`.
     */
    public fun StringReference.Plus(other: String): StringReference = impl.Plus(other)

    /**
     * Returns this string followed by the Kotlin text [other], as in `text + "!"`.
     */
    public operator fun StringReference.plus(other: String): StringReference = Plus(other)

    /**
     * Tells whether this string comes before [other] in lexicographic order, like Kotlin's `<`.
     */
    public infix fun StringReference.LessThan(other: StringReference): BooleanReference =
        impl.LessThan(other)

    /**
     * Tells whether this string comes before [other] in lexicographic order, or equals it, like
     * Kotlin's `<=`.
     */
    public infix fun StringReference.LessThanOrEqual(other: StringReference): BooleanReference =
        impl.LessThanOrEqual(other)

    /**
     * Tells whether this string comes after [other] in lexicographic order, like Kotlin's `>`.
     */
    public infix fun StringReference.GreaterThan(other: StringReference): BooleanReference =
        impl.GreaterThan(other)

    /**
     * Tells whether this string comes after [other] in lexicographic order, or equals it, like
     * Kotlin's `>=`.
     */
    public infix fun StringReference.GreaterThanOrEqual(other: StringReference): BooleanReference =
        impl.GreaterThanOrEqual(other)
}
