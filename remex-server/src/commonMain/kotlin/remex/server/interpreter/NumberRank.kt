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
package remex.server.interpreter

import remex.server.interpreter.RuntimeValue.Numeric
import remex.server.interpreter.RuntimeValue.OfDouble
import remex.server.interpreter.RuntimeValue.OfFloat
import remex.server.interpreter.RuntimeValue.OfInt
import remex.server.interpreter.RuntimeValue.OfLong

/**
 * The type Kotlin computes mixed arithmetic in, from the narrowest to the widest.
 * Byte and Short operands compute in Int, like Kotlin.
 */
internal enum class NumberRank {

    Int {

        override fun plus(left: Numeric, right: Numeric) = OfInt(left.toInt() + right.toInt())

        override fun minus(left: Numeric, right: Numeric) = OfInt(left.toInt() - right.toInt())

        override fun times(left: Numeric, right: Numeric) = OfInt(left.toInt() * right.toInt())

        override fun div(left: Numeric, right: Numeric) = OfInt(left.toInt() / right.toInt())

        override fun rem(left: Numeric, right: Numeric) = OfInt(left.toInt() % right.toInt())

        override fun compare(left: Numeric, right: Numeric) = left.toInt().compareTo(right.toInt())

        override fun equal(left: Numeric, right: Numeric) = left.toInt() == right.toInt()
    },

    Long {

        override fun plus(left: Numeric, right: Numeric) = OfLong(left.toLong() + right.toLong())

        override fun minus(left: Numeric, right: Numeric) = OfLong(left.toLong() - right.toLong())

        override fun times(left: Numeric, right: Numeric) = OfLong(left.toLong() * right.toLong())

        override fun div(left: Numeric, right: Numeric) = OfLong(left.toLong() / right.toLong())

        override fun rem(left: Numeric, right: Numeric) = OfLong(left.toLong() % right.toLong())

        override fun compare(left: Numeric, right: Numeric) =
            left.toLong().compareTo(right.toLong())

        override fun equal(left: Numeric, right: Numeric) = left.toLong() == right.toLong()
    },

    Float {

        override fun plus(left: Numeric, right: Numeric) = OfFloat(left.toFloat() + right.toFloat())

        override fun minus(left: Numeric, right: Numeric) =
            OfFloat(left.toFloat() - right.toFloat())

        override fun times(left: Numeric, right: Numeric) =
            OfFloat(left.toFloat() * right.toFloat())

        override fun div(left: Numeric, right: Numeric) = OfFloat(left.toFloat() / right.toFloat())

        override fun rem(left: Numeric, right: Numeric) = OfFloat(left.toFloat() % right.toFloat())

        override fun compare(left: Numeric, right: Numeric) =
            left.toFloat().compareTo(right.toFloat())

        override fun equal(left: Numeric, right: Numeric) = left.toFloat() == right.toFloat()
    },

    Double {

        override fun plus(left: Numeric, right: Numeric) =
            OfDouble(left.toDouble() + right.toDouble())

        override fun minus(left: Numeric, right: Numeric) =
            OfDouble(left.toDouble() - right.toDouble())

        override fun times(left: Numeric, right: Numeric) =
            OfDouble(left.toDouble() * right.toDouble())

        override fun div(left: Numeric, right: Numeric) =
            OfDouble(left.toDouble() / right.toDouble())

        override fun rem(left: Numeric, right: Numeric) =
            OfDouble(left.toDouble() % right.toDouble())

        override fun compare(left: Numeric, right: Numeric) =
            left.toDouble().compareTo(right.toDouble())

        override fun equal(left: Numeric, right: Numeric) = left.toDouble() == right.toDouble()
    };

    abstract fun plus(left: Numeric, right: Numeric): RuntimeValue

    abstract fun minus(left: Numeric, right: Numeric): RuntimeValue

    abstract fun times(left: Numeric, right: Numeric): RuntimeValue

    abstract fun div(left: Numeric, right: Numeric): RuntimeValue

    abstract fun rem(left: Numeric, right: Numeric): RuntimeValue

    abstract fun compare(left: Numeric, right: Numeric): kotlin.Int

    /**
     * Like Kotlin == on numbers, so NaN differs from itself.
     */
    abstract fun equal(left: Numeric, right: Numeric): Boolean
}
