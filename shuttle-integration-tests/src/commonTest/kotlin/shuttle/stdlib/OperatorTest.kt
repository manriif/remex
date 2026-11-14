package shuttle.stdlib

import kotlinx.coroutines.test.runTest
import shuttle.RoundTripClientEnvironment
import shuttle.RoundTripServerEnvironment
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.stdlib.dsl.All
import shuttle.client.stdlib.dsl.Any
import shuttle.client.stdlib.dsl.Check
import shuttle.client.stdlib.dsl.ChunkedSequence
import shuttle.client.stdlib.dsl.Count
import shuttle.client.stdlib.dsl.DropWhile
import shuttle.client.stdlib.dsl.Filter
import shuttle.client.stdlib.dsl.FilterNot
import shuttle.client.stdlib.dsl.ForEach
import shuttle.client.stdlib.dsl.ForEachIndexed
import shuttle.client.stdlib.dsl.GreaterThan
import shuttle.client.stdlib.dsl.IndexOfFirst
import shuttle.client.stdlib.dsl.IndexOfLast
import shuttle.client.stdlib.dsl.IsDigit
import shuttle.client.stdlib.dsl.IsLetter
import shuttle.client.stdlib.dsl.IsLetterOrDigit
import shuttle.client.stdlib.dsl.IsWhitespace
import shuttle.client.stdlib.dsl.LessThan
import shuttle.client.stdlib.dsl.LineSequence
import shuttle.client.stdlib.dsl.Literal
import shuttle.client.stdlib.dsl.None
import shuttle.client.stdlib.dsl.SplitToSequence
import shuttle.client.stdlib.dsl.TakeWhile
import shuttle.client.stdlib.dsl.div
import shuttle.client.stdlib.dsl.minus
import shuttle.client.stdlib.dsl.plus
import shuttle.client.stdlib.dsl.times
import shuttle.client.stdlib.dsl.unaryMinus
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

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

// The stdlib operators, sequences, inline functions and preconditions, run on the server.
class OperatorTest {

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

        val result = computed(Text("", 3))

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

        val result = split(Text("x,y,,z", 0))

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

        val result = scanned(Text("ab12c3", 0))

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

        assertEquals(1, checked(Text("one", 1)).value)

        val failure = assertFailsWith<kotlin.IllegalStateException> {
            checked(Text("zero", 0))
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
