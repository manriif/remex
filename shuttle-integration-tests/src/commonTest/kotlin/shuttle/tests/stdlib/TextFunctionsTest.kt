package shuttle.tests.stdlib

import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.CompareTo
import shuttle.client.stdlib.dsl.Contains
import shuttle.client.stdlib.dsl.DigitToChar
import shuttle.client.stdlib.dsl.DigitToIntOrNull
import shuttle.client.stdlib.dsl.DropLast
import shuttle.client.stdlib.dsl.EndsWith
import shuttle.client.stdlib.dsl.Escape
import shuttle.client.stdlib.dsl.EscapeReplacement
import shuttle.client.stdlib.dsl.First
import shuttle.client.stdlib.dsl.FirstOrNull
import shuttle.client.stdlib.dsl.GetOrNull
import shuttle.client.stdlib.dsl.HexToInt
import shuttle.client.stdlib.dsl.HexToLong
import shuttle.client.stdlib.dsl.IsBlank
import shuttle.client.stdlib.dsl.IsEmpty
import shuttle.client.stdlib.dsl.IsLowerCase
import shuttle.client.stdlib.dsl.IsNotBlank
import shuttle.client.stdlib.dsl.IsNotEmpty
import shuttle.client.stdlib.dsl.IsUpperCase
import shuttle.client.stdlib.dsl.Last
import shuttle.client.stdlib.dsl.LastOrNull
import shuttle.client.stdlib.dsl.LowercaseChar
import shuttle.client.stdlib.dsl.MatchAt
import shuttle.client.stdlib.dsl.MatchesAt
import shuttle.client.stdlib.dsl.PadEnd
import shuttle.client.stdlib.dsl.PadStart
import shuttle.client.stdlib.dsl.RemovePrefix
import shuttle.client.stdlib.dsl.RemoveSuffix
import shuttle.client.stdlib.dsl.RemoveSurrounding
import shuttle.client.stdlib.dsl.Reversed
import shuttle.client.stdlib.dsl.StartsWith
import shuttle.client.stdlib.dsl.Substring
import shuttle.client.stdlib.dsl.SubstringAfter
import shuttle.client.stdlib.dsl.SubstringBeforeLast
import shuttle.client.stdlib.dsl.TakeLast
import shuttle.client.stdlib.dsl.Titlecase
import shuttle.client.stdlib.dsl.ToBoolean
import shuttle.client.stdlib.dsl.ToBooleanStrict
import shuttle.client.stdlib.dsl.ToDouble
import shuttle.client.stdlib.dsl.ToDoubleOrNull
import shuttle.client.stdlib.dsl.ToFloat
import shuttle.client.stdlib.dsl.ToFloatOrNull
import shuttle.client.stdlib.dsl.ToLong
import shuttle.client.stdlib.dsl.ToLongOrNull
import shuttle.client.stdlib.dsl.ToRegex
import shuttle.client.stdlib.dsl.ToString
import shuttle.client.stdlib.dsl.TrimEnd
import shuttle.client.stdlib.dsl.TrimStart
import shuttle.client.stdlib.dsl.Uppercase
import shuttle.client.stdlib.dsl.UppercaseChar
import shuttle.tests.roundTrip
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
