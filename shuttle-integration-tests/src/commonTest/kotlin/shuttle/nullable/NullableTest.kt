package shuttle.nullable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.service.dsl.Literal
import shuttle.client.service.dsl.Null
import shuttle.client.service.dsl.plus
import shuttle.nullable.dsl.OrCompute
import shuttle.nullable.dsl.OrFail
import shuttle.nullable.dsl.OrZero
import shuttle.nullable.dsl.Paged
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

class NullableTest {

    // Present and absent models cross both ways, nested ones and nullable leaves included.
    @Test
    fun function() = nullable { client ->
        val absent = client.find("a", null, null).await()

        assertEquals("a", absent.name)
        assertNull(absent.window)

        val bounded = client.find("b", Range(1, 5, null, 2.seconds), null).await()

        assertEquals(1, bounded.window?.start)
        assertEquals(5, bounded.window?.end)

        val limited = client.find("c", Range(2, null, Limit(3), 4.seconds), null).await()

        assertEquals(7, limited.window?.end)

        val open = client.find("d", Range(3, null, null, 1.seconds), null).await()

        assertEquals(3, open.window?.start)
        assertNull(open.window?.end)
    }

    // A program checks the presence, reads the model and builds a nullable output.
    @Test
    fun program() = nullable { client ->
        val span by client.programs.creating(Request, Answer) { request ->
            val bounds = request.bounds

            If(bounds.IsNotNull()) {
                val present = bounds.OrThrow()
                val span = Optional(Span(present.low, present.high))
                Return(Answer(bounds.IsNull(), span, request.timeout))
            }

            Answer(bounds.IsNull(), Null, request.timeout)
        }

        val absent = span(Request("a", null, null)).await()

        assertEquals(true, absent.missing)
        assertNull(absent.span)

        val present = span(Request("b", Bounds(1, null), 3.seconds)).await()

        assertEquals(false, present.missing)
        assertEquals(1, present.span?.low)
        assertNull(present.span?.high)
        assertEquals(3.seconds, present.timeout)
    }

    // Reading an absent model fails the program.
    @Test
    fun orThrow() = nullable { client ->
        val low by client.programs.creating(Request, Answer) { request ->
            val bounds = request.bounds.OrThrow()
            val span = Span(bounds.low, bounds.high)

            // A model and a composite fill a nullable field as they are, like a builtin.
            var answer by Answer(Literal(true), span, Literal(1.seconds))
            answer = Answer(Literal(false), Optional(span), Optional(Literal(2.seconds)))
            Return(answer)
        }

        val answer = low(Request("a", Bounds(4, 6), null)).await()

        assertEquals(4, answer.span?.low)
        assertEquals(2.seconds, answer.timeout)

        assertFailsWith<NullPointerException> {
            low(Request("b", null, null)).await()
        }
    }

    // A nullable composite crosses both ways, present or absent.
    @Test
    fun composite() = nullable { client ->
        val deadline = Instant.fromEpochSeconds(100, 7)

        assertEquals(deadline, client.find("a", null, deadline).await().deadline)
        assertNull(client.find("b", null, null).await().deadline)
    }

    // A defaulted nullable field given as null stays null, a left out one takes its default.
    @Test
    fun defaults() = nullable { client ->
        val paged by client.programs.creating(Request, Pages) { request ->
            val name = request.name
            val deadline = Literal(Instant.fromEpochSeconds(9))

            // A model is built like a program model. It fills a nullable field as it is, like a
            // composite.
            Pages(
                left = Paged(name),
                given = Paged(name, number = Null, limit = Null, deadline = Null),
                number = Paged(name, Literal(2), limit = Limit(Literal(4)), deadline = deadline),
                earlier = Paged(name, number = Null(Int))
            )
        }

        val result = paged(Request("abc", null, null)).await()

        assertEquals("abc 3 3 1", result.left)
        assertEquals("abc null null null", result.given)
        assertEquals("abc 2 4 9", result.number)
        assertEquals("abc null 0 1", result.earlier)

        // A direct call passes the Kotlin model, its defaults already applied.
        assertEquals("abc null 0 1", client.paged("abc", number = null).await())
    }

    // A function input built by hand is a program value. A given field keeps its presence,
    // even a builtin or a Null, so a given null differs from a left out one.
    @Test
    fun handBuilt() = nullable { client ->
        val compared by client.programs.creating(Request, Compared) { request ->
            val name = request.name
            var page by Page(name, Literal(2), Limit(Literal(1)), Null)
            page = Page(name, Optional(Null), Null, Null)

            val given = Optional(Page(name, Null(Int), Null, Null))
            val left = Optional(Page(name, Null, Null, Null))

            Compared(
                text = Optional(page).ToString(),
                given = Optional(page) Equals given,
                left = Optional(page) Equals left
            )
        }

        val result = compared(Request("abc", null, null)).await()

        assertEquals("Page(text=abc, number=null, limit=null, deadline=null)", result.text)
        assertEquals(true, result.given)
        assertEquals(false, result.left)
    }

    // Below an absent model, its nullable models and composites are absent too.
    @Test
    fun absentNested() = nullable { client ->
        val absent by client.programs.creating(Request, Levels) { _ -> Levels(Null) }

        val present by client.programs.creating(Request, Levels) { _ ->
            Levels(Level(Null, Literal(3.seconds)))
        }

        assertNull(absent(Request("a", null, null)).await().level)

        val level = present(Request("b", null, null)).await().level

        assertNull(level?.depth)
        assertEquals(3.seconds, level?.timeout)
    }

    // A nullable composite of a program transfer flows inside a program, present or absent.
    @Test
    fun transferComposite() = nullable { client ->
        val timings by client.programs.creating(Request, Timings) { request ->
            val name = request.name

            // A nullable field of a program transfer takes a bare value or Null, like any other.
            val produced by Produce(Timed) { collector ->
                collector.Emit(Timed(name, Literal(2.seconds)))
                collector.Emit(Timed(name, Null))
                collector.Emit(Timed(name, Optional(Literal(3.seconds))))
            }

            var total by Literal(0.seconds)
            var missing by 0

            For(produced) { _, timed ->
                If(timed.timeout.IsNull()) {
                    missing += Literal(1)
                }

                total += timed.timeout.OrElse(Literal(0.seconds))
            }

            Timings(total, missing)
        }

        val result = timings(Request("a", null, null)).await()

        assertEquals(5.seconds, result.total)
        assertEquals(1, result.missing)
    }

    // A program transfer is a program input and output, its nullable composite included.
    @Test
    fun transferOutput() = nullable { client ->
        val echo by client.programs.creating(Timed, Timed) { timed ->
            Timed(timed.name, timed.timeout)
        }

        val present = echo(Timed("a", 2.seconds)).await()

        assertEquals("a", present.name)
        assertEquals(2.seconds, present.timeout)
        assertNull(echo(Timed("b", null)).await().timeout)
    }

    // A program model built in a program takes bare values and Null in its nullable fields.
    @Test
    fun programModel() = nullable { client ->
        val built by client.programs.creating(Request, Answer) { request ->
            val copy = Request(request.name, Bounds(Literal(1), Null), Null)
            val bounds = copy.bounds.OrThrow()

            Answer(copy.timeout.IsNull(), Span(bounds.low, bounds.high), Null)
        }

        val result = built(Request("a", null, null)).await()

        assertEquals(true, result.missing)
        assertEquals(1, result.span?.low)
        assertNull(result.span?.high)
    }

    // An optional compares and falls back with a bare value or Null. A typed null is called
    // with the companion of its type, like Null(Int) or Null(Duration).
    @Test
    fun optionalArguments() = nullable { client ->
        val checked by client.programs.creating(Request, Checks) { request ->
            val timeout = request.timeout

            Checks(
                bare = timeout Equals Literal(2.seconds),
                absent = timeout Equals Null,
                typed = Null(Duration) Equals timeout,
                fallback = timeout.OrElse(Null).OrElse(Literal(1.seconds)),
                zero = OrZero(Null),
                three = OrZero(Literal(3)),
                typedZero = OrZero(Null(Int)),
                computed = Null(Int).OrCompute { Literal(5) },
                given = Optional(Literal(7)).OrCompute { Literal(0) },
                generic = Optional(Literal(3)).OrFail()
            )
        }

        val given = checked(Request("a", null, 2.seconds)).await()

        assertEquals(true, given.bare)
        assertEquals(false, given.absent)
        assertEquals(false, given.typed)
        assertEquals(2.seconds, given.fallback)
        assertEquals(0, given.zero)
        assertEquals(3, given.three)
        assertEquals(0, given.typedZero)
        assertEquals(5, given.computed)
        assertEquals(7, given.given)
        assertEquals(3, given.generic)

        val missing = checked(Request("b", null, null)).await()

        assertEquals(false, missing.bare)
        assertEquals(true, missing.absent)
        assertEquals(true, missing.typed)
        assertEquals(1.seconds, missing.fallback)
    }

    // A bare Null that no field shapes fails the program, pointing to typed nulls.
    @Test
    fun shapelessNull() = nullable { client ->
        val shapeless by client.programs.creating(Request, Answer) { _ ->
            val task = Async { Null }
            Answer(Literal(true), task.Await(), Null)
        }

        val failure = assertFailsWith<IllegalStateException> {
            shapeless(Request("a", null, null)).await()
        }

        assertEquals(true, failure.message?.startsWith("Null has no shape here"))
    }

    // Kotlin types widen an Int compared with a String, so the client refuses the program while
    // it builds it, before the server runs it.
    @Test
    fun widenedComparison() = nullable { client ->
        val widened by client.programs.creating(Request, Answer) { request ->
            val bounds = request.bounds.OrThrow()
            Answer(bounds.high Equals Literal("a"), Null, Null)
        }

        val failure = assertFailsWith<IllegalArgumentException> {
            widened(Request("a", Bounds(1, 2), null)).await()
        }

        assertEquals("Int cannot be combined with String", failure.message)
    }

    // A client service built with an argument, which its inline functions read.
    @Test
    fun clientServiceArgument() = nullable(NullableClientService(zero = 7)) { client ->
        val checked by client.programs.creating(Request, Checks) { request ->
            Checks(
                bare = Literal(true),
                absent = Literal(false),
                typed = Literal(false),
                fallback = request.timeout.OrElse(Literal(1.seconds)),
                zero = OrZero(Null),
                three = OrZero(Literal(3)),
                typedZero = OrZero(Null(Int)),
                computed = Literal(0),
                given = Literal(0),
                generic = Literal(0)
            )
        }

        assertEquals(7, checked(Request("a", null, null)).await().zero)
    }

    private fun nullable(
        service: NullableClientService = NullableClientService(),
        block: suspend (ShuttleClient<NullableClientEnvironment>) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(NullableServerEnvironment(), transport)
        val client = ShuttleClient(NullableClientEnvironment(service), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
