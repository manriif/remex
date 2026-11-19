package shuttle.tests.stdlib

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.tests.RoundTripClientEnvironment
import shuttle.tests.RoundTripServerEnvironment
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class SubjectWhenTest {

    // A branch takes the values it equals, as Kotlin values or references, or a range.
    @Test
    fun ints() = run { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val label by When(value) {
                Equals(1, 2) { Literal("small") }
                In(3..9) { Literal("digit") }
                Equals(value * Literal(1)) { Literal("itself") }
            }.Else {
                Literal("never")
            }

            Return(label)
        }

        assertEquals("small", labels(2))
        assertEquals("digit", labels(7))
        assertEquals("itself", labels(42))
    }

    // A long takes Kotlin longs and ranges, and a subject computed from the input.
    @Test
    fun longs() = run { client ->
        val sizes by client.programs.creating(Long.adapter, String.adapter) { value ->
            val size by When(value * Literal(1000L)) {
                In(0L..999L) { Literal("bytes") }
                In(1_000L..999_999L) { Literal("kilobytes") }
            }.Else {
                Literal("large")
            }

            Return(size)
        }

        assertEquals("bytes", sizes(0))
        assertEquals("kilobytes", sizes(5))
        assertEquals("large", sizes(1000))
    }

    // Strings and chars, a char taking ranges too.
    @Test
    fun stringsAndChars() = run { client ->
        val kinds by client.programs.creating(String.adapter, String.adapter) { text ->
            val word by When(text) {
                Equals("yes", "y") { Literal("agreed") }
                Equals("no") { Literal("refused") }
            }.Else {
                Literal("unknown")
            }

            val initial by When(text[Literal(0)]) {
                In('a'..'m') { Literal("first half") }
                Equals('y', 'z') { Literal("end") }
            }.Else {
                Literal("other")
            }

            Return(word + Literal(", ") + initial)
        }

        assertEquals("agreed, end", kinds("yes"))
        assertEquals("unknown, first half", kinds("maybe"))
        assertEquals("refused, other", kinds("no"))
    }

    // A branch takes several ranges or collections, like Kotlin's in a..b, in c ->.
    @Test
    fun rangesAndCollections() = run { client ->
        val grades by client.programs.creating(Double.adapter, String.adapter) { score ->
            val names by ListOf(Literal("bob"), Literal("cy"))

            val grade by When(score) {
                In(0.0..4.9, 9.5..10.0) { Literal("extreme") }
                In(5.0..9.4) { Literal("middle") }
            }.Else {
                Literal("invalid")
            }

            val name by When(Literal("cy")) {
                In(names) { Literal("known") }
                In("a".."m") { Literal("early") }
            }.Else {
                Literal("unknown")
            }

            Return(grade + Literal(", ") + name)
        }

        assertEquals("extreme, known", grades(2.0))
        assertEquals("middle, known", grades(7.0))
        assertEquals("invalid, known", grades(11.0))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun run(block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(RoundTripServerEnvironment(), transport)
            val client = ShuttleClient(RoundTripClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
