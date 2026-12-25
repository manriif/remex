/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.adapter.Mapper
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.impl
import remex.reference.BooleanReference
import remex.reference.CompositeReference
import remex.reference.IntReference
import remex.reference.StringReference

/**
 * The operations of composites, the Kotlin types that a mapper turns into a builtin or a model,
 * like the `Instant` and the `Duration` of the stdlib.
 *
 * A program holds a composite as the value that it maps to, and compares it through that value.
 */
public interface CompositeOperations {

    /**
     * Tells whether this value equals [other], like Kotlin's `==`.
     */
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.Equals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.Equals(other)

    /**
     * Tells whether this value differs from [other], like Kotlin's `!=`.
     */
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.NotEquals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.NotEquals(other)

    /**
     * Returns the text of the value that the composite maps to, like the `toString` of a data
     * class.
     */
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.ToString(): StringReference =
        impl.ToString()

    /**
     * Compares this value with [other], like Kotlin's `compareTo`, and gives a negative number,
     * zero or a positive number. An enum compares by its entry, and another composite by its Kotlin
     * value, which the server rebuilds.
     */
    public fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.CompareTo(
        other: CompositeReference<T, M>
    ): IntReference = impl.CompareTo(other)

    /**
     * Tells whether this value comes before [other], like Kotlin's `<`.
     */
    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.LessThan(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.LessThan(Zero)

    /**
     * Tells whether this value comes before [other] or equals it, like Kotlin's `<=`.
     */
    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.LessThanOrEqual(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.LessThanOrEqual(Zero)

    /**
     * Tells whether this value comes after [other], like Kotlin's `>`.
     */
    public infix fun <T : Comparable<T>, M : Mapper<*, *>> CompositeReference<T, M>.GreaterThan(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.CompareTo(other).impl.GreaterThan(Zero)

    /**
     * Tells whether this value comes after [other] or equals it, like Kotlin's `>=`.
     */
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.GreaterThanOrEqual(
        other: CompositeReference<T, M>
    ): BooleanReference where T : Comparable<T> =
        impl.CompareTo(other).impl.GreaterThanOrEqual(Zero)
}

private val Zero: IntReference
    get() = Literals.Literal(0)
