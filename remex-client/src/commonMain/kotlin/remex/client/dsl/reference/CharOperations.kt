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
@file:Suppress("FunctionName", "PropertyName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.client.dsl.range.CharReferenceRange
import remex.client.dsl.range.Progression
import remex.reference.BooleanReference
import remex.reference.CharReference
import remex.reference.IntReference

/**
 * The operations of `Char` values in programs, like the members of Kotlin's `Char`. Every scope of
 * a program offers them, through `LiteralScope`.
 */
public interface CharOperations {

    /**
     * The code of this character, like Kotlin's `Char.code`.
     */
    public val CharReference.Code: IntReference
        get() = impl.Code

    /**
     * Returns the character after this one.
     */
    public fun CharReference.Inc(): CharReference = impl.Inc()

    /**
     * Returns the character after this one.
     */
    public operator fun CharReference.inc(): CharReference = Inc()

    /**
     * Returns the character before this one.
     */
    public fun CharReference.Dec(): CharReference = impl.Dec()

    /**
     * Returns the character before this one.
     */
    public operator fun CharReference.dec(): CharReference = Dec()

    /**
     * Returns the character [other] codes after this one.
     */
    public fun CharReference.Plus(other: IntReference): CharReference = impl.Plus(other)

    /**
     * Returns the character [other] codes after this one.
     */
    public operator fun CharReference.plus(other: IntReference): CharReference = Plus(other)

    /**
     * Returns how many codes this character is after [other].
     */
    public fun CharReference.Minus(other: CharReference): IntReference = impl.Minus(other)

    /**
     * Returns how many codes this character is after [other].
     */
    public operator fun CharReference.minus(other: CharReference): IntReference = Minus(other)

    /**
     * Returns the character [other] codes before this one.
     */
    public fun CharReference.Minus(other: IntReference): CharReference = impl.Minus(other)

    /**
     * Returns the character [other] codes before this one.
     */
    public operator fun CharReference.minus(other: IntReference): CharReference = Minus(other)

    /**
     * Tells whether this value is less than [other].
     */
    public infix fun CharReference.LessThan(other: CharReference): BooleanReference =
        impl.LessThan(other)

    /**
     * Tells whether this value is less than or equal to [other].
     */
    public infix fun CharReference.LessThanOrEqual(other: CharReference): BooleanReference =
        impl.LessThanOrEqual(other)

    /**
     * Tells whether this value is greater than [other].
     */
    public infix fun CharReference.GreaterThan(other: CharReference): BooleanReference =
        impl.GreaterThan(other)

    /**
     * Tells whether this value is greater than or equal to [other].
     */
    public infix fun CharReference.GreaterThanOrEqual(other: CharReference): BooleanReference =
        impl.GreaterThanOrEqual(other)

    ///////////////////////////////////////////////////////////////////////////
    // Ranges
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the range from this value to [other], included.
     */
    public fun CharReference.RangeTo(other: CharReference): CharReferenceRange = impl.RangeTo(other)

    /**
     * Returns the range from this value to [other], included.
     */
    public operator fun CharReference.rangeTo(other: CharReference): CharReferenceRange =
        RangeTo(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public fun CharReference.RangeUntil(other: CharReference): CharReferenceRange =
        impl.RangeUntil(other)

    /**
     * Returns the range from this value to [other], excluded.
     */
    public operator fun CharReference.rangeUntil(other: CharReference): CharReferenceRange =
        RangeUntil(other)

    /**
     * Returns the progression from this value down to [other], included.
     */
    public infix fun CharReference.DownTo(
        other: CharReference
    ): Progression<CharReference, IntReference> = impl.DownTo(other)
}
