package shuttle.tests.stdlib

import kotlinx.coroutines.test.runTest
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.Contains
import shuttle.client.stdlib.dsl.ContainsMatchIn
import shuttle.client.stdlib.dsl.Find
import shuttle.client.stdlib.dsl.FindAll
import shuttle.client.stdlib.dsl.FromLiteral
import shuttle.client.stdlib.dsl.GroupValues
import shuttle.client.stdlib.dsl.JoinToString
import shuttle.client.stdlib.dsl.Literal
import shuttle.client.stdlib.dsl.MatchEntire
import shuttle.client.stdlib.dsl.Matches
import shuttle.client.stdlib.dsl.Next
import shuttle.client.stdlib.dsl.Options
import shuttle.client.stdlib.dsl.Pattern
import shuttle.client.stdlib.dsl.Replace
import shuttle.client.stdlib.dsl.ReplaceFirst
import shuttle.client.stdlib.dsl.Split
import shuttle.client.stdlib.dsl.SplitToSequence
import shuttle.client.stdlib.dsl.ToList
import shuttle.client.stdlib.dsl.ToRegex
import shuttle.client.stdlib.dsl.Value
import shuttle.server.ShuttleServer
import shuttle.tests.RoundTripClientEnvironment
import shuttle.tests.RoundTripServerEnvironment
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

@ProgramOutput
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

@ProgramOutput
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
    fun matches() = run { client ->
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
                transformed = regex.Replace(text) { match -> match.GroupValues[2] },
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
    fun searches() = run { client ->
        val searched by client.programs.creating(String.adapter, Searched) { text ->
            val digits by Literal(Regex("\\d+"))
            val letters by Literal(Regex("[a-z]+", RegexOption.IGNORE_CASE))
            val dotted by Regex.FromLiteral(Literal("a.b"))

            Searched(
                ignoringCase = Literal("ABC").Matches(letters),
                contained = text Contains digits,
                found = digits.ContainsMatchIn(text),
                literal = dotted.Matches(Literal("a.b")),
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
