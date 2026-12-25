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

import remex.client.adapter.adapter
import remex.client.stdlib.dsl.CompareTo
import remex.client.stdlib.dsl.Contains
import remex.client.stdlib.dsl.DigitToChar
import remex.client.stdlib.dsl.DigitToIntOrNull
import remex.client.stdlib.dsl.DropLast
import remex.client.stdlib.dsl.EndsWith
import remex.client.stdlib.dsl.Escape
import remex.client.stdlib.dsl.EscapeReplacement
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.FirstOrNull
import remex.client.stdlib.dsl.GetOrNull
import remex.client.stdlib.dsl.HexToInt
import remex.client.stdlib.dsl.HexToLong
import remex.client.stdlib.dsl.IsBlank
import remex.client.stdlib.dsl.IsEmpty
import remex.client.stdlib.dsl.IsLowerCase
import remex.client.stdlib.dsl.IsNotBlank
import remex.client.stdlib.dsl.IsNotEmpty
import remex.client.stdlib.dsl.IsUpperCase
import remex.client.stdlib.dsl.Last
import remex.client.stdlib.dsl.LastOrNull
import remex.client.stdlib.dsl.LowercaseChar
import remex.client.stdlib.dsl.MatchAt
import remex.client.stdlib.dsl.MatchesAt
import remex.client.stdlib.dsl.PadEnd
import remex.client.stdlib.dsl.PadStart
import remex.client.stdlib.dsl.RemovePrefix
import remex.client.stdlib.dsl.RemoveSuffix
import remex.client.stdlib.dsl.RemoveSurrounding
import remex.client.stdlib.dsl.Reversed
import remex.client.stdlib.dsl.StartsWith
import remex.client.stdlib.dsl.Substring
import remex.client.stdlib.dsl.SubstringAfter
import remex.client.stdlib.dsl.SubstringBeforeLast
import remex.client.stdlib.dsl.TakeLast
import remex.client.stdlib.dsl.Titlecase
import remex.client.stdlib.dsl.ToBoolean
import remex.client.stdlib.dsl.ToBooleanStrict
import remex.client.stdlib.dsl.ToDouble
import remex.client.stdlib.dsl.ToDoubleOrNull
import remex.client.stdlib.dsl.ToFloat
import remex.client.stdlib.dsl.ToFloatOrNull
import remex.client.stdlib.dsl.ToLong
import remex.client.stdlib.dsl.ToLongOrNull
import remex.client.stdlib.dsl.ToRegex
import remex.client.stdlib.dsl.TrimEnd
import remex.client.stdlib.dsl.TrimStart
import remex.client.stdlib.dsl.Uppercase
import remex.client.stdlib.dsl.UppercaseChar
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals

class TextFunctionsTest {

    @Test
    fun strings() = roundTrip { client ->
        val computed by client.programs.creating(String.adapter, Results) { text ->
            Results(
                ListOf(
                    text.CompareTo(Literal("ABC"), Literal(true)).ToString(),
                    text.DropLast(Literal(1)), text.First().ToString(),
                    text.FirstOrNull().ToString(), text.Last().ToString(),
                    text.LastOrNull().ToString(), text.GetOrNull(Literal(2)).ToString(),
                    text.IsBlank().ToString(), text.IsNotBlank().ToString(),
                    text.IsEmpty().ToString(), text.IsNotEmpty().ToString(),
                    text.PadStart(Literal(8), Literal('*')), text.PadEnd(Literal(8), Literal('*')),
                    text.RemovePrefix(Literal("a")), text.RemoveSuffix(Literal("c")),
                    text.RemoveSurrounding(Literal("a")), text.Reversed(),
                    text.TakeLast(Literal(2)), text.Substring(Literal(1)),
                    text.Substring(Literal(0), Literal(2)), text.SubstringAfter(Literal("b")),
                    text.SubstringBeforeLast(Literal("b")), text.TrimStart(), text.TrimEnd(),
                    text.Uppercase(), text.Contains(Literal("BC"), Literal(true)).ToString(),
                    text.StartsWith(Literal("a")).ToString(),
                    text.EndsWith(Literal("c")).ToString(),
                    text.ToBoolean().ToString(), text.ToDoubleOrNull().ToString(),
                    text.ToFloatOrNull().ToString(), text.ToLongOrNull().ToString(),
                    text.ToLongOrNull(Literal(16)).ToString()
                )
            )
        }

        listOf("abc", "  aba  ", "ABC", "1f", "TRUE", "-12.5").forEach { text ->
            val expected = listOf(
                text.compareTo("ABC", true),
                text.dropLast(1), text.first(),
                text.firstOrNull(), text.last(),
                text.lastOrNull(), text.getOrNull(2),
                text.isBlank(), text.isNotBlank(),
                text.isEmpty(), text.isNotEmpty(),
                text.padStart(8, '*'), text.padEnd(8, '*'),
                text.removePrefix("a"), text.removeSuffix("c"),
                text.removeSurrounding("a"), text.reversed(),
                text.takeLast(2), text.substring(1),
                text.substring(0, 2), text.substringAfter("b"),
                text.substringBeforeLast("b"), text.trimStart(), text.trimEnd(),
                text.uppercase(), text.contains("BC", true),
                text.startsWith("a"), text.endsWith("c"),
                text.toBoolean(), text.toDoubleOrNull(),
                text.toFloatOrNull(), text.toLongOrNull(),
                text.toLongOrNull(16)
            )

            assertEquals(expected.map { it.toString() }, computed(text).values, "for \"$text\"")
        }
    }

    // The conversions that fail on what they cannot read, given what they can.
    @Test
    fun parsing() = roundTrip { client ->
        val computed by client.programs.creating(String.adapter, Results) { _ ->
            Results(
                ListOf(
                    Literal("1f").HexToInt().ToString(), Literal("1f").HexToLong().ToString(),
                    Literal("-12").ToLong().ToString(),
                    Literal("ff").ToLong(Literal(16)).ToString(),
                    Literal("2.5").ToDouble().ToString(), Literal("2.5").ToFloat().ToString(),
                    Literal("true").ToBooleanStrict().ToString(),
                    Literal(7).DigitToChar().ToString()
                )
            )
        }

        val expected = listOf(
            "1f".hexToInt(), "1f".hexToLong(),
            "-12".toLong(), "ff".toLong(16),
            "2.5".toDouble(), "2.5".toFloat(),
            "true".toBooleanStrict(), 7.digitToChar()
        )

        assertEquals(expected.map(Any::toString), computed("").values)
    }

    @Test
    fun chars() = roundTrip { client ->
        val computed by client.programs.creating(Char.adapter, Results) { char ->
            Results(
                ListOf(
                    char.IsLowerCase().ToString(), char.IsUpperCase().ToString(),
                    char.LowercaseChar().ToString(), char.UppercaseChar().ToString(),
                    char.Uppercase(), char.Titlecase(),
                    char.DigitToIntOrNull().ToString(),
                    char.DigitToIntOrNull(Literal(16)).ToString()
                )
            )
        }

        listOf('a', 'Z', '7', 'f', 'ß').forEach { char ->
            val expected = listOf(
                char.isLowerCase(), char.isUpperCase(),
                char.lowercaseChar(), char.uppercaseChar(),
                char.uppercase(), char.titlecase(),
                char.digitToIntOrNull(), char.digitToIntOrNull(16)
            )

            assertEquals(expected.map { it.toString() }, computed(char).values, "for '$char'")
        }
    }

    @Test
    fun regexes() = roundTrip { client ->
        val computed by client.programs.creating(String.adapter, Results) { text ->
            val bees = Literal("b+").ToRegex()

            Results(
                ListOf(
                    Regex.Escape(text), Regex.EscapeReplacement(text),
                    bees.MatchesAt(text, Literal(1)).ToString(),
                    bees.MatchAt(text, Literal(1)).IsNull().ToString()
                )
            )
        }

        listOf("abbc", "a.b$1").forEach { text ->
            val bees = Regex("b+")

            val expected = listOf(
                Regex.escape(text), Regex.escapeReplacement(text),
                bees.matchesAt(text, 1).toString(),
                (bees.matchAt(text, 1) == null).toString()
            )

            assertEquals(expected, computed(text).values, "for \"$text\"")
        }
    }
}
