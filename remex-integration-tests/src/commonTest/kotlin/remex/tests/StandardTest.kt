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
package remex.tests

import remex.annotation.Model
import remex.client.stdlib.dsl.AbsoluteValue
import remex.client.stdlib.dsl.CheckNotNull
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.Now
import remex.client.stdlib.dsl.Repeat
import remex.client.stdlib.dsl.Require
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Model
class Count(val value: Int)

@Model
class Timed(val value: Int, val measured: Duration, val elapsed: Duration)

@Model
class Outcome(val fast: Int?, val slow: Int?)

@Model
class Moment(val now: Instant)

// The Kotlin standard functions programs have, run on the server.
class StandardTest {

    @Test
    fun repeat() = roundTrip { client ->
        val sum by client.programs.creating(Count, Timed) { count ->
            var sum by 0

            Repeat(count.Value) { sum += it }

            Return(Timed(sum.AbsoluteValue, Literal(Duration.ZERO), Literal(Duration.ZERO)))
        }

        assertEquals(10, sum(Count(5)).value)
    }

    @Test
    fun preconditions() = roundTrip { client ->
        val required by client.programs.creating(Count, Timed) { count ->
            Require(count.Value GreaterThan Literal(0))
            Return(Timed(count.Value, Literal(Duration.ZERO), Literal(Duration.ZERO)))
        }

        val checked by client.programs.creating(Count, Timed) { _ ->
            val missing: Int? = null
            val zero = Literal(Duration.ZERO)

            Return(Timed(CheckNotNull(Literal(missing)), zero, zero))
        }

        assertEquals(1, required(Count(1)).value)

        val requirement = assertFailsWith<IllegalArgumentException> {
            required(Count(0))
        }

        assertEquals("Failed requirement.", requirement.message)

        val check = assertFailsWith<IllegalStateException> {
            checked(Count(0))
        }

        assertEquals("Required value was null.", check.message)
    }

    @Test
    fun time() = roundTrip { client ->
        val measured by client.programs.creating(Count, Timed) { count ->
            val [value, measured] = MeasureTimedValue {
                Delay(Literal(20.milliseconds))
                count.Value
            }

            val elapsed = MeasureTime { Delay(Literal(20L)) }

            Return(Timed(value, measured, elapsed))
        }

        val result = measured(Count(7))
        assertEquals(7, result.value)

        // Node's timers count whole milliseconds, so a delay can end up to a millisecond early.
        assertTrue(result.measured >= 19.milliseconds, "measured ${result.measured}")
        assertTrue(result.elapsed >= 19.milliseconds, "elapsed ${result.elapsed}")
    }

    @Test
    fun timeout() = roundTrip { client ->
        val raced by client.programs.creating(Count, Outcome) { count ->
            val fast = WithTimeoutOrNull(Literal(5_000.milliseconds)) { count.Value }

            val slow = WithTimeoutOrNull(Literal(20.milliseconds)) {
                Delay(Literal(5_000L))
                count.Value
            }

            Return(Outcome(fast, slow))
        }

        val outcome = raced(Count(3))
        assertEquals(3, outcome.fast)
        assertNull(outcome.slow)
    }

    @Test
    fun clock() = roundTrip { client ->
        val now by client.programs.creating(Count, Moment) { _ ->
            Return(Moment(Clock.System.Now()))
        }

        val before = Clock.System.now()
        val moment = now(Count(0)).now

        assertTrue(moment >= before && moment <= Clock.System.now(), "moment $moment")
    }
}
