package shuttle.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import shuttle.RoundTripClientEnvironment
import shuttle.RoundTripServerEnvironment
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.service.dsl.All
import shuttle.client.service.dsl.Any
import shuttle.client.service.dsl.Check
import shuttle.client.service.dsl.ChunkedSequence
import shuttle.client.service.dsl.Count
import shuttle.client.service.dsl.DropWhile
import shuttle.client.service.dsl.Filter
import shuttle.client.service.dsl.FilterNot
import shuttle.client.service.dsl.ForEach
import shuttle.client.service.dsl.ForEachIndexed
import shuttle.client.service.dsl.GreaterThan
import shuttle.client.service.dsl.IndexOfFirst
import shuttle.client.service.dsl.IndexOfLast
import shuttle.client.service.dsl.IsDigit
import shuttle.client.service.dsl.IsLetter
import shuttle.client.service.dsl.IsLetterOrDigit
import shuttle.client.service.dsl.IsWhitespace
import shuttle.client.service.dsl.LessThan
import shuttle.client.service.dsl.LineSequence
import shuttle.client.service.dsl.Literal
import shuttle.client.service.dsl.None
import shuttle.client.service.dsl.SplitToSequence
import shuttle.client.service.dsl.TakeWhile
import shuttle.client.service.dsl.div
import shuttle.client.service.dsl.minus
import shuttle.client.service.dsl.plus
import shuttle.client.service.dsl.times
import shuttle.client.service.dsl.unaryMinus
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport

@ProgramInput
class Text(val value: String, val number: Int)

@ProgramOutput
class Durations(
    val sum: Duration,
    val scaled: Duration,
    val ratio: Double,
    val negated: Duration,
    val longer: Boolean,
    val shorter: Boolean,
    val later: Instant,
    val between: Duration,
    val earlier: Boolean
)

@ProgramOutput
class Pieces(val parts: String, val lines: Int, val chunks: String)

@ProgramOutput
class Scan(
    val any: Boolean,
    val all: Boolean,
    val none: Boolean,
    val count: Int,
    val first: Int,
    val last: Int,
    val filtered: String,
    val rejected: String,
    val taken: String,
    val dropped: String,
    val visited: String,
    val indexes: Int
)

@ProgramOutput
class Checked(val value: Int)

// The core operators, sequences and inline functions, run on the server.
class CoreTest {

    @Test
    fun operators() = run { client ->
        val computed by client.programs.creating(Text, Durations) { text ->
            val second = Literal(1.seconds)
            val half = Literal(500.milliseconds)
            val start = Literal(Instant.fromEpochSeconds(0))
            val later = start + second

            Durations(
                sum = second + half,
                scaled = second * text.number,
                ratio = second / half,
                negated = -half,
                longer = second GreaterThan half,
                shorter = second LessThan half,
                later = later,
                between = later - start,
                earlier = start LessThan later
            )
        }

        val result = computed(Text("", 3)).await()

        assertEquals(1.5.seconds, result.sum)
        assertEquals(3.seconds, result.scaled)
        assertEquals(2.0, result.ratio)
        assertEquals((-500).milliseconds, result.negated)
        assertEquals(true, result.longer)
        assertEquals(false, result.shorter)
        assertEquals(Instant.fromEpochSeconds(1), result.later)
        assertEquals(1.seconds, result.between)
        assertEquals(true, result.earlier)
    }

    @Test
    fun sequences() = run { client ->
        val split by client.programs.creating(Text, Pieces) { text ->
            var parts by ""
            var lines by 0
            var chunks by ""

            For(text.value.SplitToSequence(Literal(","))) { _, part ->
                parts += part + Literal("|")
            }

            For(Literal("a\nb\nc").LineSequence()) { _, _ -> lines += Literal(1) }

            For(Literal("abcde").ChunkedSequence(Literal(2))) { _, chunk ->
                chunks += chunk + Literal("|")
            }

            Return(Pieces(parts, lines, chunks))
        }

        val result = split(Text("x,y,,z", 0)).await()

        assertEquals("x|y||z|", result.parts)
        assertEquals(3, result.lines)
        assertEquals("ab|cd|e|", result.chunks)
    }

    @Test
    fun lambdas() = run { client ->
        val scanned by client.programs.creating(Text, Scan) { text ->
            val value = text.value
            var visited by ""
            var indexes by 0

            value.ForEach { visited += it }
            value.ForEachIndexed { index, _ -> indexes += index }

            Return(
                Scan(
                    any = value.Any { it.IsDigit() },
                    all = value.All { it.IsLetterOrDigit() },
                    none = value.None { it.IsWhitespace() },
                    count = value.Count { it.IsDigit() },
                    first = value.IndexOfFirst { it.IsDigit() },
                    last = value.IndexOfLast { it.IsLetter() },
                    filtered = value.Filter { it.IsDigit() },
                    rejected = value.FilterNot { it.IsDigit() },
                    taken = value.TakeWhile { it.IsLetter() },
                    dropped = value.DropWhile { it.IsLetter() },
                    visited = visited,
                    indexes = indexes
                )
            )
        }

        val result = scanned(Text("ab12c3", 0)).await()

        assertEquals(true, result.any)
        assertEquals(true, result.all)
        assertEquals(true, result.none)
        assertEquals(3, result.count)
        assertEquals(2, result.first)
        assertEquals(4, result.last)
        assertEquals("123", result.filtered)
        assertEquals("abc", result.rejected)
        assertEquals("ab", result.taken)
        assertEquals("12c3", result.dropped)
        assertEquals("ab12c3", result.visited)
        assertEquals(15, result.indexes)
    }

    @Test
    fun check() = run { client ->
        val checked by client.programs.creating(Text, Checked) { text ->
            Check(text.number GreaterThan Literal(0)) { Literal("Not positive: ") + text.value }
            Return(Checked(text.number))
        }

        assertEquals(1, checked(Text("one", 1)).await().value)

        val failure = assertFailsWith<IllegalStateException> {
            checked(Text("zero", 0)).await()
        }

        assertEquals("Not positive: zero", failure.message)
    }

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
