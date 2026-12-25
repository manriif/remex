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
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Abs
import remex.client.stdlib.dsl.Contains
import remex.client.stdlib.dsl.ContentToString
import remex.client.stdlib.dsl.Decode
import remex.client.stdlib.dsl.DecodeToString
import remex.client.stdlib.dsl.DigitToInt
import remex.client.stdlib.dsl.Encode
import remex.client.stdlib.dsl.EncodeToByteArray
import remex.client.stdlib.dsl.EpochSeconds
import remex.client.stdlib.dsl.Equals
import remex.client.stdlib.dsl.HexToByteArray
import remex.client.stdlib.dsl.InWholeSeconds
import remex.client.stdlib.dsl.IndexOf
import remex.client.stdlib.dsl.IsNegative
import remex.client.stdlib.dsl.IsNullOrBlank
import remex.client.stdlib.dsl.IsNullOrEmpty
import remex.client.stdlib.dsl.LastIndex
import remex.client.stdlib.dsl.LastIndexOf
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.Log
import remex.client.stdlib.dsl.Max
import remex.client.stdlib.dsl.Min
import remex.client.stdlib.dsl.NextDouble
import remex.client.stdlib.dsl.NextInt
import remex.client.stdlib.dsl.NextLong
import remex.client.stdlib.dsl.OrEmpty
import remex.client.stdlib.dsl.Parse
import remex.client.stdlib.dsl.ParseHex
import remex.client.stdlib.dsl.ParseIsoString
import remex.client.stdlib.dsl.ParseOrNull
import remex.client.stdlib.dsl.Replace
import remex.client.stdlib.dsl.Round
import remex.client.stdlib.dsl.Sqrt
import remex.client.stdlib.dsl.SubstringAfterLast
import remex.client.stdlib.dsl.SubstringBefore
import remex.client.stdlib.dsl.ToBooleanStrictOrNull
import remex.client.stdlib.dsl.ToHexString
import remex.client.stdlib.dsl.ToInt
import remex.client.stdlib.dsl.ToIntOrNull
import remex.client.stdlib.dsl.ToIsoString
import remex.client.stdlib.dsl.plus
import remex.client.stdlib.dsl.unaryMinus
import remex.tests.roundTrip
import kotlin.io.encoding.Base64
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Model
class Numbers(
    val root: Double,
    val rounded: Double,
    val logarithm: Double,
    val absolute: Int,
    val smaller: Long,
    val larger: Float,
    val random: Int,
    val bounded: Long,
    val chance: Double
)

@Model
class Encoded(
    val base64: String,
    val decoded: String,
    val hex: String,
    val bytes: String,
    val zeros: String,
    val found: Boolean,
    val missing: Boolean
)

@Model
class Times(
    val seconds: Long,
    val iso: String,
    val parsed: Duration,
    val missing: Duration?,
    val negative: Boolean,
    val instant: Instant,
    val epoch: Long,
    val uuid: String
)

@Model
class Texts(
    val before: String,
    val after: String,
    val number: Int,
    val hex: Int,
    val missing: Int?,
    val same: Boolean,
    val letter: Boolean,
    val digit: Int,
    val strict: Boolean?,
    val replaced: String,
    val last: Int,
    val nullOrEmpty: Boolean,
    val blank: Boolean,
    val orEmpty: String,
    val slash: Int,
    val nextSlash: Int,
    val insensitive: Int,
    val lastSlash: Int,
    val lastBefore: Int
)

// The Kotlin standard library functions the stdlib service adds, run on the server.
class StdlibTest {

    @Test
    fun numbers() = roundTrip { client ->
        val computed by client.programs.creating(Text, Numbers) { text ->
            Return(
                Numbers(
                    root = Sqrt(Literal(16.0)),
                    rounded = Round(Literal(2.6)),
                    logarithm = Log(Literal(8.0), Literal(2.0)),
                    absolute = Abs(text.Number),
                    smaller = Min(Literal(3L), Literal(5L)),
                    larger = Max(Literal(1.5f), Literal(2.5f)),
                    random = Random.NextInt(Literal(10)),
                    bounded = Random.NextLong(Literal(5L), Literal(6L)),
                    chance = Random.NextDouble()
                )
            )
        }

        val result = computed(Text("", -4))

        assertEquals(4.0, result.root)
        assertEquals(3.0, result.rounded)
        assertEquals(3.0, result.logarithm)
        assertEquals(4, result.absolute)
        assertEquals(3L, result.smaller)
        assertEquals(2.5f, result.larger)
        assertTrue(result.random in 0..<10, "random ${result.random}")
        assertEquals(5L, result.bounded)
        assertTrue(result.chance in 0.0..<1.0, "chance ${result.chance}")
    }

    // A byte array literal, and unsigned literals with their arithmetic.
    @Test
    fun bytesAndUnsigned() = roundTrip { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val text = Literal(byteArrayOf(104, 105)).DecodeToString()
            Return(text + "/" + (Literal(2u) + Literal(3u)).ToString())
        }

        assertEquals("hi/5", described(0))
    }

    @Test
    fun encodings() = roundTrip { client ->
        val encoded by client.programs.creating(Text, Encoded) { text ->
            val bytes = text.Value.EncodeToByteArray()

            Return(
                Encoded(
                    base64 = Base64.Encode(bytes),
                    decoded = Base64.Decode(Literal("aGk=")).DecodeToString(),
                    hex = bytes.ToHexString(),
                    bytes = Literal("6869").HexToByteArray().ContentToString(),
                    zeros = ByteArray(Literal(3)).ContentToString(),
                    found = bytes Contains Literal(105.toByte()),
                    missing = Null(ByteArray::class).IsNull()
                )
            )
        }

        val result = encoded(Text("hi", 0))

        assertEquals("aGk=", result.base64)
        assertEquals("hi", result.decoded)
        assertEquals("6869", result.hex)
        assertEquals("[104, 105]", result.bytes)
        assertEquals("[0, 0, 0]", result.zeros)
        assertEquals(true, result.found)
        assertEquals(true, result.missing)
    }

    @Test
    fun times() = roundTrip { client ->
        val parsed by client.programs.creating(Text, Times) { text ->
            val duration = Duration.Parse(text.Value)
            val instant = Instant.Parse(Literal("1970-01-01T00:00:10Z"))
            val uuid = Uuid.ParseHex(Literal("00112233445566778899aabbccddeeff"))

            Return(
                Times(
                    seconds = duration.InWholeSeconds,
                    iso = duration.ToIsoString(),
                    parsed = Duration.ParseIsoString(Literal("PT2S")),
                    missing = Duration.ParseOrNull(Literal("nope")),
                    negative = (-duration).IsNegative(),
                    instant = instant,
                    epoch = instant.EpochSeconds,
                    uuid = uuid.ToHexString()
                )
            )
        }

        val result = parsed(Text("1m 30s", 0))

        assertEquals(90L, result.seconds)
        assertEquals("PT1M30S", result.iso)
        assertEquals(2.seconds, result.parsed)
        assertNull(result.missing)
        assertEquals(true, result.negative)
        assertEquals(Instant.fromEpochSeconds(10), result.instant)
        assertEquals(10L, result.epoch)
        assertEquals("00112233445566778899aabbccddeeff", result.uuid)
    }

    @Test
    fun texts() = roundTrip { client ->
        val read by client.programs.creating(Text, Texts) { text ->
            val path = text.Value

            Return(
                Texts(
                    before = path.SubstringBefore(Literal("/")),
                    after = path.SubstringAfterLast(Literal("/")),
                    number = Literal("42").ToInt(),
                    hex = Literal("ff").ToInt(Literal(16)),
                    missing = Literal("x").ToIntOrNull(Literal(10)),
                    same = Literal("ABC").Equals(Literal("abc"), Literal(true)),
                    letter = Literal('A').Equals(Literal('a'), Literal(true)),
                    digit = Literal('f').DigitToInt(Literal(16)),
                    strict = Literal("true").ToBooleanStrictOrNull(),
                    replaced = path.Replace(Literal('/'), Literal('.')),
                    last = path.LastIndex,
                    nullOrEmpty = Null(String).IsNullOrEmpty(),
                    blank = path.IsNullOrBlank(),
                    orEmpty = Null(String).OrEmpty(),
                    slash = path.IndexOf(Literal("/")),
                    nextSlash = path.IndexOf(Literal("/"), startIndex = Literal(2)),
                    insensitive = Literal("ABC").IndexOf(Literal("b"), ignoreCase = Literal(true)),
                    lastSlash = path.LastIndexOf(Literal("/")),
                    lastBefore = path.LastIndexOf(Literal('/'), startIndex = Literal(2))
                )
            )
        }

        val result = read(Text("a/b/c", 0))

        assertEquals("a", result.before)
        assertEquals("c", result.after)
        assertEquals(42, result.number)
        assertEquals(255, result.hex)
        assertNull(result.missing)
        assertEquals(true, result.same)
        assertEquals(true, result.letter)
        assertEquals(15, result.digit)
        assertEquals(true, result.strict)
        assertEquals("a.b.c", result.replaced)
        assertEquals(4, result.last)
        assertEquals(true, result.nullOrEmpty)
        assertEquals(false, result.blank)
        assertEquals("", result.orEmpty)
        assertEquals(1, result.slash)
        assertEquals(3, result.nextSlash)
        assertEquals(1, result.insensitive)
        assertEquals(3, result.lastSlash)
        assertEquals(1, result.lastBefore)
    }
}
