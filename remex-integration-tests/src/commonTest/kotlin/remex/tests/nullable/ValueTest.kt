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
package remex.tests.nullable

import kotlinx.coroutines.test.runTest
import remex.annotation.Model
import remex.client.RemexClient
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.RequireNotNull
import remex.server.RemexServer
import remex.tests.TestTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Model
class Described(
    val text: String,
    val model: String,
    val timeout: String,
    val low: Int?,
    val same: Boolean,
    val fallback: Int
)

@Model
class Held(
    val awaited: Span,
    val timed: Span?,
    val measured: Span,
    val held: Span,
    val span: Duration
)

@Model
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
            val bounds = request.Bounds
            val fallback = Bounds(Literal(9), Literal(null as Int?))

            Return(
                Described(
                    text = bounds.ToString(),
                    model = bounds.OrElse(fallback).ToString(),
                    timeout = request.Timeout.ToString(),
                    low = bounds.Let { it.Low },
                    same = bounds Equals bounds,
                    fallback = bounds.OrElse(fallback).Low
                )
            )
        }

        val present = described(Request("a", Bounds(1, null), 3.seconds))

        assertEquals("Bounds(low=1, high=null)", present.text)
        assertEquals("Bounds(low=1, high=null)", present.model)
        assertEquals("3s", present.timeout)
        assertEquals(1, present.low)
        assertEquals(true, present.same)
        assertEquals(1, present.fallback)

        val absent = described(Request("b", null, null))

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
            val bounds = RequireNotNull(request.Bounds)

            val awaited = Async { Span(bounds.Low, bounds.High) }.Await()
            val timed = WithTimeoutOrNull(Literal(5.seconds)) { Span(bounds.Low, Literal(2)) }

            val [measured, _] = MeasureTimedValue {
                Span(bounds.High.OrElse(Literal(3)), bounds.High)
            }

            var span by Span(bounds.Low, bounds.High)
            span = Span(Literal(7), Literal(null as Int?))

            var timeout by request.Timeout.OrThrow()
            timeout = Literal(1.seconds)

            Return(Held(awaited, timed, measured, span, timeout))
        }

        val result = held(Request("a", Bounds(4, null), 3.seconds))

        assertEquals(4, result.awaited.low)
        assertNull(result.awaited.high)
        assertEquals(2, result.timed?.high)
        assertEquals(3, result.measured.low)
        assertEquals(7, result.held.low)
        assertNull(result.held.high)
        assertEquals(1.seconds, result.span)

        assertFailsWith<IllegalArgumentException> {
            held(Request("b", null, 3.seconds))
        }
    }

    // Null fits any nullable field. Null(Span) has the shape of its model, so a var can later
    // hold one.
    @Test
    fun nulls() = values { client ->
        val nulls by client.programs.creating(Request, Nulls) { request ->
            var later by Null(Span)

            If(request.Bounds.IsNotNull()) {
                val bounds = request.Bounds.OrThrow()
                later = Optional(Span(bounds.Low, bounds.High))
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

        val absent = nulls(Request("a", null, null))

        assertNull(absent.span)
        assertNull(absent.later)
        assertNull(absent.timeout)
        assertNull(absent.high)
        assertEquals("null", absent.text)

        val present = nulls(Request("b", Bounds(1, null), null))

        assertEquals(1, present.later?.low)
        assertEquals("Span(low=1, high=null)", present.text)
    }

    // A bare Null in a model field takes the shape of the field, so the twin holding it can be
    // held in a var, replaced by a present model, and cross a task.
    @Test
    fun shaped() = values { client ->
        val shaped by client.programs.creating(Request, Answer) { request ->
            val high = Span(Literal(1), Null).High
            var answer by Answer(high.IsNull(), Null, Null)

            If(request.Bounds.IsNotNull()) {
                val bounds = request.Bounds.OrThrow()
                answer = Answer(Literal(false), Optional(Span(bounds.Low, bounds.High)), Null)
            }

            Return(Async { answer }.Await())
        }

        val absent = shaped(Request("a", null, null))

        assertEquals(true, absent.missing)
        assertNull(absent.span)
        assertNull(absent.timeout)

        val present = shaped(Request("b", Bounds(2, null), null))

        assertEquals(false, present.missing)
        assertEquals(2, present.span?.low)
    }

    private fun values(block: suspend (RemexClient<NullableClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(NullableServerEnvironment(), transport)
            val client = RemexClient(NullableClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
