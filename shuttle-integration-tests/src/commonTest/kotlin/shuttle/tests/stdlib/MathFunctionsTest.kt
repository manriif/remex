package shuttle.tests.stdlib

import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.Acos
import shuttle.client.stdlib.dsl.Asin
import shuttle.client.stdlib.dsl.Atan
import shuttle.client.stdlib.dsl.Atan2
import shuttle.client.stdlib.dsl.Cbrt
import shuttle.client.stdlib.dsl.Ceil
import shuttle.client.stdlib.dsl.Cos
import shuttle.client.stdlib.dsl.Exp
import shuttle.client.stdlib.dsl.Floor
import shuttle.client.stdlib.dsl.Hypot
import shuttle.client.stdlib.dsl.IsFinite
import shuttle.client.stdlib.dsl.IsInfinite
import shuttle.client.stdlib.dsl.IsNaN
import shuttle.client.stdlib.dsl.Ln
import shuttle.client.stdlib.dsl.Log10
import shuttle.client.stdlib.dsl.Log2
import shuttle.client.stdlib.dsl.Pow
import shuttle.client.stdlib.dsl.RoundToInt
import shuttle.client.stdlib.dsl.RoundToLong
import shuttle.client.stdlib.dsl.Sign
import shuttle.client.stdlib.dsl.Sin
import shuttle.client.stdlib.dsl.Tan
import shuttle.client.stdlib.dsl.Truncate
import shuttle.client.stdlib.dsl.WithSign
import shuttle.tests.roundTrip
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
