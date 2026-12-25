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
package remex.tests.stdlib

import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Acos
import remex.client.stdlib.dsl.Asin
import remex.client.stdlib.dsl.Atan
import remex.client.stdlib.dsl.Atan2
import remex.client.stdlib.dsl.Cbrt
import remex.client.stdlib.dsl.Ceil
import remex.client.stdlib.dsl.Cos
import remex.client.stdlib.dsl.Exp
import remex.client.stdlib.dsl.Floor
import remex.client.stdlib.dsl.Hypot
import remex.client.stdlib.dsl.IsFinite
import remex.client.stdlib.dsl.IsInfinite
import remex.client.stdlib.dsl.IsNaN
import remex.client.stdlib.dsl.Ln
import remex.client.stdlib.dsl.Log10
import remex.client.stdlib.dsl.Log2
import remex.client.stdlib.dsl.Pow
import remex.client.stdlib.dsl.RoundToInt
import remex.client.stdlib.dsl.RoundToLong
import remex.client.stdlib.dsl.Sign
import remex.client.stdlib.dsl.Sin
import remex.client.stdlib.dsl.Tan
import remex.client.stdlib.dsl.Truncate
import remex.client.stdlib.dsl.WithSign
import remex.tests.roundTrip
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tan
import kotlin.math.truncate
import kotlin.math.withSign
import kotlin.test.Test
import kotlin.test.assertEquals

class MathFunctionsTest {

    @Test
    fun doubles() = roundTrip { client ->
        val computed by client.programs.creating(Double.adapter, Results) { x ->
            val y = Literal(0.75)

            Results(
                ListOf(
                    Acos(x).ToString(), Asin(x).ToString(), Atan(x).ToString(),
                    Atan2(x, y).ToString(), Cbrt(x).ToString(), Ceil(x).ToString(),
                    Cos(x).ToString(), Exp(x).ToString(), Floor(x).ToString(),
                    Hypot(x, y).ToString(), Ln(x).ToString(), Log10(x).ToString(),
                    Log2(x).ToString(), x.Pow(y).ToString(), x.Pow(Literal(3)).ToString(),
                    Sin(x).ToString(), Tan(x).ToString(), Truncate(x).ToString(),
                    x.Sign.ToString(), x.WithSign(y).ToString(), x.WithSign(Literal(-1)).ToString(),
                    x.IsFinite().ToString(), x.IsInfinite().ToString(), x.IsNaN().ToString()
                )
            )
        }

        listOf(0.5, -0.25, 2.0, Double.NaN, Double.NEGATIVE_INFINITY).forEach { x ->
            val y = 0.75

            val expected = listOf(
                acos(x), asin(x), atan(x),
                atan2(x, y), cbrt(x), ceil(x),
                cos(x), exp(x), floor(x),
                hypot(x, y), ln(x), log10(x),
                log2(x), x.pow(y), x.pow(3),
                sin(x), tan(x), truncate(x),
                x.sign, x.withSign(y), x.withSign(-1),
                x.isFinite(), x.isInfinite(), x.isNaN()
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }

    @Test
    fun floats() = roundTrip { client ->
        val computed by client.programs.creating(Float.adapter, Results) { x ->
            val y = Literal(0.75f)

            Results(
                ListOf(
                    Acos(x).ToString(), Asin(x).ToString(), Atan(x).ToString(),
                    Atan2(x, y).ToString(), Cbrt(x).ToString(), Ceil(x).ToString(),
                    Cos(x).ToString(), Exp(x).ToString(), Floor(x).ToString(),
                    Hypot(x, y).ToString(), Ln(x).ToString(), Log10(x).ToString(),
                    Log2(x).ToString(), x.Pow(y).ToString(), x.Pow(Literal(3)).ToString(),
                    Sin(x).ToString(), Tan(x).ToString(), Truncate(x).ToString(),
                    x.Sign.ToString(), x.WithSign(y).ToString(), x.WithSign(Literal(-1)).ToString(),
                    x.IsFinite().ToString(), x.IsInfinite().ToString(), x.IsNaN().ToString()
                )
            )
        }

        listOf(0.5f, -0.25f, 2.0f, Float.NaN, Float.NEGATIVE_INFINITY).forEach { x ->
            val y = 0.75f

            val expected = listOf(
                acos(x), asin(x), atan(x),
                atan2(x, y), cbrt(x), ceil(x),
                cos(x), exp(x), floor(x),
                hypot(x, y), ln(x), log10(x),
                log2(x), x.pow(y), x.pow(3),
                sin(x), tan(x), truncate(x),
                x.sign, x.withSign(y), x.withSign(-1),
                x.isFinite(), x.isInfinite(), x.isNaN()
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }

    // Rounding, which fails on a value that is not a number, like Kotlin's.
    @Test
    fun rounding() = roundTrip { client ->
        val computed by client.programs.creating(Double.adapter, Results) { x ->
            val single = x.ToFloat()

            Results(
                ListOf(
                    x.RoundToInt().ToString(), x.RoundToLong().ToString(),
                    single.RoundToInt().ToString(), single.RoundToLong().ToString()
                )
            )
        }

        listOf(2.5, -2.5, 0.49, 1e12).forEach { x ->
            val single = x.toFloat()

            val expected = listOf(
                x.roundToInt(), x.roundToLong(), single.roundToInt(), single.roundToLong()
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }
}
