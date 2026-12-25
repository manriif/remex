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
import remex.client.stdlib.dsl.Contains
import remex.client.stdlib.dsl.ContainsMatchIn
import remex.client.stdlib.dsl.Find
import remex.client.stdlib.dsl.FindAll
import remex.client.stdlib.dsl.FromLiteral
import remex.client.stdlib.dsl.GroupValues
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.MatchEntire
import remex.client.stdlib.dsl.Matches
import remex.client.stdlib.dsl.Next
import remex.client.stdlib.dsl.Options
import remex.client.stdlib.dsl.Pattern
import remex.client.stdlib.dsl.Replace
import remex.client.stdlib.dsl.ReplaceFirst
import remex.client.stdlib.dsl.Split
import remex.client.stdlib.dsl.SplitToSequence
import remex.client.stdlib.dsl.ToRegex
import remex.client.stdlib.dsl.Value
import remex.tests.roundTrip
import kotlin.test.Test
import kotlin.test.assertEquals

@Model
class Matched(
    val first: String,
    val group: String,
    val next: String,
    val all: String,
    val entire: Boolean,
    val replaced: String,
    val transformed: String,
    val replacedFirst: String
)

@Model
class Searched(
    val ignoringCase: Boolean,
    val contained: Boolean,
    val found: Boolean,
    val literal: Boolean,
    val notLiteral: Boolean,
    val parts: String,
    val sequence: String,
    val pattern: String,
    val options: Int
)

class RegexTest {

    // A match stays on the server, programs read it through its members and move to the next.
    @Test
    fun matches() = roundTrip { client ->
        val matched by client.programs.creating(String.adapter, Matched) { text ->
            val regex by Literal("([a-z]+)(\\d)").ToRegex()
            val first by regex.Find(text).OrThrow()

            Matched(
                first = first.Value,
                group = first.GroupValues[1],
                next = first.Next().OrThrow().Value,
                all = regex.FindAll(text).ToList().JoinToString(Literal(",")) { it.Value },
                entire = regex.MatchEntire(text).IsNull(),
                replaced = regex.Replace(text, Literal("#")),
                transformed = regex.Replace(text) { it.GroupValues[2] },
                replacedFirst = text.ReplaceFirst(regex, Literal("#"))
            )
        }

        val result = matched("ab1 cd2 ef3")

        assertEquals("ab1", result.first)
        assertEquals("ab", result.group)
        assertEquals("cd2", result.next)
        assertEquals("ab1,cd2,ef3", result.all)
        assertEquals(true, result.entire)
        assertEquals("# # #", result.replaced)
        assertEquals("1 2 3", result.transformed)
        assertEquals("# cd2 ef3", result.replacedFirst)
    }

    // A regex literal crosses with its options.
    @Test
    fun searches() = roundTrip { client ->
        val searched by client.programs.creating(String.adapter, Searched) { text ->
            val digits by Literal(Regex("\\d+"))
            val letters by Literal(Regex("[a-z]+", RegexOption.IGNORE_CASE))
            val dotted by Regex.FromLiteral(Literal("a.b"))

            Searched(
                ignoringCase = Literal("ABC") Matches letters,
                contained = text Contains digits,
                found = digits.ContainsMatchIn(text),
                literal = dotted Matches Literal("a.b"),
                notLiteral = dotted.Matches(Literal("axb")),
                parts = text.Split(digits).JoinToString(Literal(",")),
                sequence = digits.SplitToSequence(text).ToList().JoinToString(Literal(",")),
                pattern = letters.Pattern,
                options = letters.Options.Size
            )
        }

        val result = searched("a1b22c")

        assertEquals(true, result.ignoringCase)
        assertEquals(true, result.contained)
        assertEquals(true, result.found)
        assertEquals(true, result.literal)
        assertEquals(false, result.notLiteral)
        assertEquals("a,b,c", result.parts)
        assertEquals("a,b,c", result.sequence)
        assertEquals("[a-z]+", result.pattern)
        assertEquals(1, result.options)
    }
}
