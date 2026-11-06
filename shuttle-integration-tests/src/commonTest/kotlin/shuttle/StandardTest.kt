package shuttle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.IntReference
import shuttle.client.invocable.await
import shuttle.client.service.dsl.AbsoluteValue
import shuttle.client.service.dsl.CheckNotNull
import shuttle.client.service.dsl.Literal
import shuttle.client.service.dsl.Now
import shuttle.client.service.dsl.Require
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

@ProgramInput
class Count(val value: Int)

@ProgramOutput
class Timed(val value: Int, val measured: Duration, val elapsed: Duration)

@ProgramOutput
class Outcome(val fast: Int?, val slow: Int?)

@ProgramOutput
class Moment(val now: Instant)

// The Kotlin standard functions programs have, run on the server.
class StandardTest {

    @Test
    fun repeat() = run { client ->
        val sum by client.programs.creating(Count, Timed) { count ->
            var sum by Mutable(0)

            Repeat(count.value) { index -> sum += index }

            Return(Timed(sum.AbsoluteValue, Literal(Duration.ZERO), Literal(Duration.ZERO)))
        }

        assertEquals(10, sum(Count(5)).await().value)
    }

    @Test
    fun preconditions() = run { client ->
        val required by client.programs.creating(Count, Timed) { count ->
            Require(count.value GreaterThan Literal(0))
            Return(Timed(count.value, Literal(Duration.ZERO), Literal(Duration.ZERO)))
        }

        val checked by client.programs.creating(Count, Timed) { count ->
            val missing: Int? = null
            val zero = Literal(Duration.ZERO)

            Return(Timed(CheckNotNull(Literal(missing)), zero, zero))
        }

        assertEquals(1, required(Count(1)).await().value)

        val requirement = assertFailsWith<IllegalArgumentException> {
            required(Count(0)).await()
        }

        assertEquals("Failed requirement.", requirement.message)

        val check = assertFailsWith<IllegalStateException> {
            checked(Count(0)).await()
        }

        assertEquals("Required value was null.", check.message)
    }

    @Test
    fun time() = run { client ->
        val measured by client.programs.creating(Count, Timed) { count ->
            val (value, measured) = MeasureTimedValue {
                Delay(Literal(20.milliseconds))
                count.value
            }

            val elapsed = MeasureTime { Delay(Literal(20L)) }

            Return(Timed(value, measured, elapsed))
        }

        val result = measured(Count(7)).await()
        assertEquals(7, result.value)
        assertTrue(result.measured >= 20.milliseconds, "measured ${result.measured}")
        assertTrue(result.elapsed >= 20.milliseconds, "elapsed ${result.elapsed}")
    }

    @Test
    fun timeout() = run { client ->
        val raced by client.programs.creating(Count, Outcome) { count ->
            val fast = WithTimeoutOrNull<IntReference>(Literal(5_000.milliseconds)) {
                Return(count.value)
            }

            val slow = WithTimeoutOrNull<IntReference>(Literal(20.milliseconds)) {
                Delay(Literal(5_000L))
                Return(count.value)
            }

            Return(Outcome(fast, slow))
        }

        val outcome = raced(Count(3)).await()
        assertEquals(3, outcome.fast)
        assertNull(outcome.slow)
    }

    @Test
    fun clock() = run { client ->
        val now by client.programs.creating(Count, Moment) { _ ->
            Return(Moment(Clock.System.Now()))
        }

        val before = Clock.System.now()
        val moment = now(Count(0)).await().now

        assertTrue(moment >= before && moment <= Clock.System.now(), "moment $moment")
    }

    private fun run(block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(RoundTripServerEnvironment(), transport)
            val client = ShuttleClient(RoundTripClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
