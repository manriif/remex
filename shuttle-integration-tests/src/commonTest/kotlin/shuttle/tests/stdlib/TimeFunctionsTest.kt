package shuttle.tests.stdlib

import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.AbsoluteValue
import shuttle.client.stdlib.dsl.ContentToString
import shuttle.client.stdlib.dsl.Days
import shuttle.client.stdlib.dsl.EpochSeconds
import shuttle.client.stdlib.dsl.Equals
import shuttle.client.stdlib.dsl.FromByteArray
import shuttle.client.stdlib.dsl.FromEpochMilliseconds
import shuttle.client.stdlib.dsl.FromLongs
import shuttle.client.stdlib.dsl.Hours
import shuttle.client.stdlib.dsl.InWholeDays
import shuttle.client.stdlib.dsl.InWholeHours
import shuttle.client.stdlib.dsl.InWholeMicroseconds
import shuttle.client.stdlib.dsl.InWholeMilliseconds
import shuttle.client.stdlib.dsl.InWholeMinutes
import shuttle.client.stdlib.dsl.InWholeNanoseconds
import shuttle.client.stdlib.dsl.IsDistantFuture
import shuttle.client.stdlib.dsl.IsDistantPast
import shuttle.client.stdlib.dsl.IsFinite
import shuttle.client.stdlib.dsl.IsInfinite
import shuttle.client.stdlib.dsl.IsNegative
import shuttle.client.stdlib.dsl.IsPositive
import shuttle.client.stdlib.dsl.Microseconds
import shuttle.client.stdlib.dsl.Milliseconds
import shuttle.client.stdlib.dsl.Minutes
import shuttle.client.stdlib.dsl.Nanoseconds
import shuttle.client.stdlib.dsl.NanosecondsOfSecond
import shuttle.client.stdlib.dsl.ParseIsoStringOrNull
import shuttle.client.stdlib.dsl.Random
import shuttle.client.stdlib.dsl.ToByteArray
import shuttle.client.stdlib.dsl.ToDouble
import shuttle.client.stdlib.dsl.ToEpochMilliseconds
import shuttle.client.stdlib.dsl.ToHexString
import shuttle.client.stdlib.dsl.ToInt
import shuttle.client.stdlib.dsl.ToIsoString
import shuttle.client.stdlib.dsl.ToString
import shuttle.client.stdlib.dsl.minus
import shuttle.client.stdlib.dsl.plus
import shuttle.tests.roundTrip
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
