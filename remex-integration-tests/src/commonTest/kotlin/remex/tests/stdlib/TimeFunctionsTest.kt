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
import remex.client.stdlib.dsl.AbsoluteValue
import remex.client.stdlib.dsl.ContentToString
import remex.client.stdlib.dsl.Days
import remex.client.stdlib.dsl.EpochSeconds
import remex.client.stdlib.dsl.FromByteArray
import remex.client.stdlib.dsl.FromEpochMilliseconds
import remex.client.stdlib.dsl.FromLongs
import remex.client.stdlib.dsl.Hours
import remex.client.stdlib.dsl.InWholeDays
import remex.client.stdlib.dsl.InWholeHours
import remex.client.stdlib.dsl.InWholeMicroseconds
import remex.client.stdlib.dsl.InWholeMilliseconds
import remex.client.stdlib.dsl.InWholeMinutes
import remex.client.stdlib.dsl.InWholeNanoseconds
import remex.client.stdlib.dsl.IsDistantFuture
import remex.client.stdlib.dsl.IsDistantPast
import remex.client.stdlib.dsl.IsFinite
import remex.client.stdlib.dsl.IsInfinite
import remex.client.stdlib.dsl.IsNegative
import remex.client.stdlib.dsl.IsPositive
import remex.client.stdlib.dsl.Microseconds
import remex.client.stdlib.dsl.Milliseconds
import remex.client.stdlib.dsl.Minutes
import remex.client.stdlib.dsl.Nanoseconds
import remex.client.stdlib.dsl.NanosecondsOfSecond
import remex.client.stdlib.dsl.ParseIsoStringOrNull
import remex.client.stdlib.dsl.Random
import remex.client.stdlib.dsl.ToByteArray
import remex.client.stdlib.dsl.ToEpochMilliseconds
import remex.client.stdlib.dsl.ToHexString
import remex.client.stdlib.dsl.ToIsoString
import remex.client.stdlib.dsl.minus
import remex.client.stdlib.dsl.plus
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant
import kotlin.time.isDistantFuture
import kotlin.time.isDistantPast
import kotlin.uuid.Uuid

class TimeFunctionsTest {

    @Test
    fun durations() = roundTrip { client ->
        val computed by client.programs.creating(Long.adapter, Results) { x ->
            val int = x.ToInt()
            val duration = x.Milliseconds

            Results(
                ListOf(
                    int.Nanoseconds.ToString(), int.Microseconds.ToString(),
                    int.Milliseconds.ToString(), int.Minutes.ToString(),
                    int.Hours.ToString(), int.Days.ToString(),
                    x.Nanoseconds.ToString(), x.Microseconds.ToString(),
                    x.Minutes.ToString(), x.Hours.ToString(), x.Days.ToString(),
                    x.ToDouble().Nanoseconds.ToString(),
                    duration.InWholeNanoseconds.ToString(), duration.InWholeMicroseconds.ToString(),
                    duration.InWholeMilliseconds.ToString(), duration.InWholeMinutes.ToString(),
                    duration.InWholeHours.ToString(), duration.InWholeDays.ToString(),
                    duration.IsPositive().ToString(), duration.IsNegative().ToString(),
                    duration.IsFinite().ToString(), duration.IsInfinite().ToString(),
                    duration.AbsoluteValue.ToString(), duration.ToIsoString(),
                    Duration.ParseIsoStringOrNull(duration.ToIsoString()).ToString()
                )
            )
        }

        listOf(0L, 1_500L, -90_061_001L, 3 * 86_400_000L).forEach { x ->
            val int = x.toInt()
            val duration = x.milliseconds

            val expected = listOf(
                int.nanoseconds, int.microseconds,
                int.milliseconds, int.minutes,
                int.hours, int.days,
                x.nanoseconds, x.microseconds,
                x.minutes, x.hours, x.days,
                x.toDouble().nanoseconds,
                duration.inWholeNanoseconds, duration.inWholeMicroseconds,
                duration.inWholeMilliseconds, duration.inWholeMinutes,
                duration.inWholeHours, duration.inWholeDays,
                duration.isPositive(), duration.isNegative(),
                duration.isFinite(), duration.isInfinite(),
                duration.absoluteValue, duration.toIsoString(),
                Duration.parseIsoStringOrNull(duration.toIsoString())
            )

            assertEquals(expected.map { it.toString() }, computed(x).values, "for $x")
        }
    }

    @Test
    fun instants() = roundTrip { client ->
        val computed by client.programs.creating(Long.adapter, Results) { x ->
            val instant = Instant.FromEpochMilliseconds(x)
            val later = instant + Literal(90).Minutes

            Results(
                ListOf(
                    instant.ToString(), instant.ToEpochMilliseconds().ToString(),
                    instant.EpochSeconds.ToString(), instant.NanosecondsOfSecond.ToString(),
                    instant.IsDistantPast.ToString(), instant.IsDistantFuture.ToString(),
                    later.ToString(), (later - Literal(30).Minutes).ToString(),
                    (later - instant).ToString()
                )
            )
        }

        listOf(0L, 1_234_567L, -1_500L).forEach { x ->
            val instant = Instant.fromEpochMilliseconds(x)
            val later = instant + 90.minutes

            val expected = listOf(
                instant, instant.toEpochMilliseconds(),
                instant.epochSeconds, instant.nanosecondsOfSecond,
                instant.isDistantPast, instant.isDistantFuture,
                later, later - 30.minutes,
                later - instant
            )

            assertEquals(expected.map { it.toString() }, computed(x).values, "for $x")
        }
    }

    @Test
    fun uuids() = roundTrip { client ->
        val computed by client.programs.creating(Long.adapter, Results) { x ->
            val uuid = Uuid.FromLongs(x, Literal(42L))

            Results(
                ListOf(
                    uuid.ToString(), uuid.ToHexString(), uuid.ToByteArray().ContentToString(),
                    Uuid.FromByteArray(uuid.ToByteArray()).ToString(),
                    (Uuid.Random() Equals Uuid.Random()).ToString()
                )
            )
        }

        listOf(0L, -1L, 0x0123456789ABCDEFL).forEach { x ->
            val uuid = Uuid.fromLongs(x, 42L)

            val expected = listOf(
                uuid.toString(), uuid.toHexString(), uuid.toByteArray().contentToString(),
                Uuid.fromByteArray(uuid.toByteArray()).toString(),
                "false"
            )

            assertEquals(expected, computed(x).values, "for $x")
        }
    }
}
