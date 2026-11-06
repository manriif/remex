package shuttle.nullable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.service.dsl.Literal
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

class NullableTest {

    // Present and absent models cross both ways, nested ones and nullable leaves included.
    @Test
    fun function() = nullable { client ->
        val absent = client.find(Query("a", null, null)).await()

        assertEquals("a", absent.name)
        assertNull(absent.window)

        val bounded = client.find(Query("b", Range(1, 5, null, 2.seconds), null)).await()

        assertEquals(1, bounded.window?.start)
        assertEquals(5, bounded.window?.end)

        val limited = client.find(Query("c", Range(2, null, Limit(3), 4.seconds), null)).await()

        assertEquals(7, limited.window?.end)

        val open = client.find(Query("d", Range(3, null, null, 1.seconds), null)).await()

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

            Return(Answer(bounds.IsNull(), NullModel(), request.timeout))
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
            val span = Optional(Span(bounds.low, bounds.high))
            Return(Answer(Literal(false), span, Optional(Literal(2.seconds))))
        }

        assertEquals(4, low(Request("a", Bounds(4, 6), null)).await().span?.low)

        assertFailsWith<NullPointerException> {
            low(Request("b", null, null)).await()
        }
    }

    // A nullable composite crosses both ways, present or absent.
    @Test
    fun composite() = nullable { client ->
        val deadline = Instant.fromEpochSeconds(100, 7)

        assertEquals(deadline, client.find(Query("a", null, deadline)).await().deadline)
        assertNull(client.find(Query("b", null, null)).await().deadline)
    }

    private fun nullable(block: suspend (ShuttleClient<NullableClientEnvironment>) -> Unit) =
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
