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

import remex.client.compiler.reference.capability.numeric
import remex.reference.BooleanReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.NumberReference

/**
 * The operations that every number has, like the members of Kotlin's numbers.
 *
 * A number compares with a number of any other type, like in Kotlin. The comparisons are infix
 * functions, like `LessThan`, since the comparison operators of Kotlin give a `Boolean` that only
 * the client could compute.
 */
public interface NumberOperations {

    /**
     * Returns this value plus one, like Kotlin's `inc`.
     */
    public fun <N : NumberReference<N>> N.Inc(): N = numeric.Inc()

    /**
     * Returns this value plus one, as in `count++`.
     */
    public operator fun <N : NumberReference<N>> N.inc(): N = Inc()

    /**
     * Returns this value minus one, like Kotlin's `dec`.
     */
    public fun <N : NumberReference<N>> N.Dec(): N = numeric.Dec()

    /**
     * Returns this value minus one, as in `count--`.
     */
    public operator fun <N : NumberReference<N>> N.dec(): N = Dec()

    /**
     * Returns this value, like Kotlin's unary `+`.
     */
    public fun <N : NumberReference<N>> N.UnaryPlus(): N = numeric.UnaryPlus()

    /**
     * Returns this value, as in `+value`.
     */
    public operator fun <N : NumberReference<N>> N.unaryPlus(): N = UnaryPlus()

    /**
     * Returns the opposite of this value, like Kotlin's unary `-`.
     */
    public fun <N : NumberReference<N>> N.UnaryMinus(): N = numeric.UnaryMinus()

    /**
     * Returns the opposite of this value, as in `-value`.
     */
    public operator fun <N : NumberReference<N>> N.unaryMinus(): N = UnaryMinus()

    /**
     * Converts this value to an `Int`, like Kotlin's `toInt`.
     */
    public fun <N : NumberReference<N>> N.ToInt(): IntReference = numeric.ToInt()

    /**
     * Converts this value to a `Long`, like Kotlin's `toLong`.
     */
    public fun <N : NumberReference<N>> N.ToLong(): LongReference = numeric.ToLong()

    /**
     * Converts this value to a `Float`, like Kotlin's `toFloat`.
     */
    public fun <N : NumberReference<N>> N.ToFloat(): FloatReference = numeric.ToFloat()

    /**
     * Converts this value to a `Double`, like Kotlin's `toDouble`.
     */
    public fun <N : NumberReference<N>> N.ToDouble(): DoubleReference = numeric.ToDouble()

    /**
     * Tells whether this value is less than [other], like Kotlin's `<`.
     */
    public infix fun <N : NumberReference<N>> N.LessThan(
        other: NumberReference<*>
    ): BooleanReference = numeric.LessThan(other)

    /**
     * Tells whether this value is less than or equal to [other], like Kotlin's `<=`.
     */
    public infix fun <N : NumberReference<N>> N.LessThanOrEqual(
        other: NumberReference<*>
    ): BooleanReference = numeric.LessThanOrEqual(other)

    /**
     * Tells whether this value is greater than [other], like Kotlin's `>`.
     */
    public infix fun <N : NumberReference<N>> N.GreaterThan(
        other: NumberReference<*>
    ): BooleanReference = numeric.GreaterThan(other)

    /**
     * Tells whether this value is greater than or equal to [other], like Kotlin's `>=`.
     */
    public infix fun <N : NumberReference<N>> N.GreaterThanOrEqual(
        other: NumberReference<*>
    ): BooleanReference = numeric.GreaterThanOrEqual(other)
}
