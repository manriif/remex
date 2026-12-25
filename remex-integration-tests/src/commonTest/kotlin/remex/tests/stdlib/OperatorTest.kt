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

import remex.annotation.Model
import remex.client.stdlib.dsl.All
import remex.client.stdlib.dsl.Any
import remex.client.stdlib.dsl.Check
import remex.client.stdlib.dsl.ChunkedSequence
import remex.client.stdlib.dsl.Count
import remex.client.stdlib.dsl.DropWhile
import remex.client.stdlib.dsl.Filter
import remex.client.stdlib.dsl.FilterNot
import remex.client.stdlib.dsl.ForEach
import remex.client.stdlib.dsl.ForEachIndexed
import remex.client.stdlib.dsl.IndexOfFirst
import remex.client.stdlib.dsl.IndexOfLast
import remex.client.stdlib.dsl.IsDigit
import remex.client.stdlib.dsl.IsLetter
import remex.client.stdlib.dsl.IsLetterOrDigit
import remex.client.stdlib.dsl.IsWhitespace
import remex.client.stdlib.dsl.LineSequence
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.None
import remex.client.stdlib.dsl.SplitToSequence
import remex.client.stdlib.dsl.TakeWhile
import remex.client.stdlib.dsl.div
import remex.client.stdlib.dsl.minus
import remex.client.stdlib.dsl.plus
import remex.client.stdlib.dsl.times
import remex.client.stdlib.dsl.unaryMinus
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Model
class Text(val value: String, val number: Int)

@Model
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

@Model
class Pieces(val parts: String, val lines: Int, val chunks: String)

@Model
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

@Model
class Checked(val value: Int)

// The stdlib operators, sequences, inline functions and preconditions, run on the server.
class OperatorTest {

    @Test
    fun operators() = roundTrip { client ->
        val computed by client.programs.creating(Text, Durations) { text ->
            val second = Literal(1.seconds)
            val half = Literal(500.milliseconds)
            val start = Literal(Instant.fromEpochSeconds(0))
            val later = start + second

            Durations(
                sum = second + half,
                scaled = second * text.Number,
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
    fun sequences() = roundTrip { client ->
        val split by client.programs.creating(Text, Pieces) { text ->
            var parts by ""
            var lines by 0
            var chunks by ""

            For(text.Value.SplitToSequence(Literal(","))) { _, part ->
                parts += part + Literal("|")
            }

            For(Literal("a\nb\nc").LineSequence()) { _, _ ->
                lines += Literal(1)
            }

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
    fun lambdas() = roundTrip { client ->
        val scanned by client.programs.creating(Text, Scan) { text ->
            val value = text.Value
            var visited by ""
            var indexes by 0

            value.ForEach { visited += it }

            value.ForEachIndexed { index, _ ->
                indexes += index
            }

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
    fun check() = roundTrip { client ->
        val checked by client.programs.creating(Text, Checked) { text ->
            Check(text.Number GreaterThan Literal(0)) { Literal("Not positive: ") + text.Value }
            Return(Checked(text.Number))
        }

        assertEquals(1, checked(Text("one", 1)).value)

        val failure = assertFailsWith<IllegalStateException> {
            checked(Text("zero", 0))
        }

        assertEquals("Not positive: zero", failure.message)
    }
}
