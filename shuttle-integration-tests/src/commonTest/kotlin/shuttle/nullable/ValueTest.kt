package shuttle.nullable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.asReference
import shuttle.client.invocable.await
import shuttle.client.service.dsl.Literal
import shuttle.client.service.dsl.RequireNotNull
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

@ProgramOutput
class Described(
    val text: String,
    val model: String,
    val timeout: String,
    val low: Int?,
    val same: Boolean,
    val fallback: Int
)

@ProgramOutput
class Held(
    val awaited: Span,
    val timed: Span?,
    val measured: Span,
    val held: Span,
    val span: Duration
)

@ProgramOutput
class Nulls(
    val span: Span?,
    val later: Span?,
    val timeout: Duration?,
    val high: Int?,
    val text: String
)

// Models, composites and builtins behave alike behind an optional, and as program values.
class ValueTest {

    @Test
    fun optionals() = values { client ->
        val described by client.programs.creating(Request, Described) { request ->
            val bounds = request.bounds
            val fallback = Bounds(Literal(9), Literal(null as Int?))

            Return(
                Described(
                    text = bounds.ToString(),
                    model = bounds.OrElse(fallback).ToString(),
                    timeout = request.timeout.ToString(),
                    low = bounds.Map { it.low },
                    same = bounds Equals bounds,
                    fallback = bounds.OrElse(fallback).low
                )
            )
        }

        val present = described(Request("a", Bounds(1, null), 3.seconds)).await()

        assertEquals("Bounds(low=1, high=null)", present.text)
        assertEquals("Bounds(low=1, high=null)", present.model)
        assertEquals("DurationParts(seconds=3, nanoseconds=0)", present.timeout)
        assertEquals(1, present.low)
        assertEquals(true, present.same)
        assertEquals(1, present.fallback)

        val absent = described(Request("b", null, null)).await()

        assertEquals("null", absent.text)
        assertEquals("Bounds(low=9, high=null)", absent.model)
        assertEquals("null", absent.timeout)
        assertNull(absent.low)
        assertEquals(true, absent.same)
        assertEquals(9, absent.fallback)
    }

    // A model crosses tasks, is measured and held in a var like a builtin.
    @Test
    fun held() = values { client ->
        val held by client.programs.creating(Request, Held) { request ->
            val bounds = RequireNotNull(request.bounds)

            val awaited = Async { Span(bounds.low, bounds.high) }.Await()
            val timed = WithTimeoutOrNull(Literal(5.seconds)) { Span(bounds.low, Literal(2)) }

            val (measured, _) = MeasureTimedValue {
                Span(bounds.high.OrElse(Literal(3)), bounds.high)
            }

            var span by Span(bounds.low, bounds.high)
            span = Span(Literal(7), Literal(null as Int?))

            var timeout by request.timeout.OrThrow()
            timeout = Literal(1.seconds)

            Return(Held(awaited, timed, measured, span, timeout))
        }

        val result = held(Request("a", Bounds(4, null), 3.seconds)).await()

        assertEquals(4, result.awaited.low)
        assertNull(result.awaited.high)
        assertEquals(2, result.timed?.high)
        assertEquals(3, result.measured.low)
        assertEquals(7, result.held.low)
        assertNull(result.held.high)
        assertEquals(1.seconds, result.span)

        assertFailsWith<IllegalArgumentException> {
            held(Request("b", null, 3.seconds)).await()
        }
    }

    // Null fits any nullable field. Null(Span) has the shape of its model, so a var can later
    // hold one.
    @Test
    fun nulls() = values { client ->
        val nulls by client.programs.creating(Request, Nulls) { request ->
            var later by Null(Span)

            If(request.bounds.IsNotNull()) {
                val bounds = request.bounds.OrThrow()
                later = Optional(Span(bounds.low, bounds.high))
            }

            Return(
                Nulls(
                    span = Null,
                    later = later,
                    timeout = Literal(null as Duration?),
                    high = Null,
                    text = later.ToString()
                )
            )
        }

        val absent = nulls(Request("a", null, null)).await()

        assertNull(absent.span)
        assertNull(absent.later)
        assertNull(absent.timeout)
        assertNull(absent.high)
        assertEquals("null", absent.text)

        val present = nulls(Request("b", Bounds(1, null), null)).await()

        assertEquals(1, present.later?.low)
        assertEquals("Span(low=1, high=null)", present.text)
    }

    // A bare Null in a model field takes the shape of the field, so the twin holding it can be
    // held in a var, replaced by a present model, and cross a task.
    @Test
    fun shaped() = values { client ->
        val shaped by client.programs.creating(Request, Answer) { request ->
            val high = Span(Literal(1), Null).high.asReference()
            var answer by Answer(high.IsNull(), Null, Null)

            If(request.bounds.IsNotNull()) {
                val bounds = request.bounds.OrThrow()
                answer = Answer(Literal(false), Optional(Span(bounds.low, bounds.high)), Null)
            }

            Return(Async { answer }.Await())
        }

        val absent = shaped(Request("a", null, null)).await()

        assertEquals(true, absent.missing)
        assertNull(absent.span)
        assertNull(absent.timeout)

        val present = shaped(Request("b", Bounds(2, null), null)).await()

        assertEquals(false, present.missing)
        assertEquals(2, present.span?.low)
    }

    private fun values(block: suspend (ShuttleClient<NullableClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(NullableServerEnvironment(), transport)
            val client = ShuttleClient(NullableClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
