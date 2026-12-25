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
package remex.tests.nullable

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.client.stdlib.dsl.Literal
import remex.client.stdlib.dsl.Null
import remex.client.stdlib.dsl.plus
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.StringReference
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.nullable.dsl.OrCompute
import remex.tests.nullable.dsl.OrFail
import remex.tests.nullable.dsl.OrSecond
import remex.tests.nullable.dsl.OrUnit
import remex.tests.nullable.dsl.OrZero
import remex.tests.nullable.dsl.Paged
import remex.tests.nullable.dsl.Width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class NullableTest {

    // Present and absent models cross both ways, nested ones and nullable leaves included.
    @Test
    fun function() = nullable { client ->
        val absent = client.find("a", null, null)

        assertEquals("a", absent.name)
        assertNull(absent.window)

        val bounded = client.find("b", Range(1, 5, null, 2.seconds), null)

        assertEquals(1, bounded.window?.start)
        assertEquals(5, bounded.window?.end)

        val limited = client.find("c", Range(2, null, Limit(3), 4.seconds), null)

        assertEquals(7, limited.window?.end)

        val open = client.find("d", Range(3, null, null, 1.seconds), null)

        assertEquals(3, open.window?.start)
        assertNull(open.window?.end)
    }

    // A program checks the presence, reads the model and builds a nullable output.
    @Test
    fun program() = nullable { client ->
        val span by client.programs.creating(Request, Answer) { request ->
            val bounds = request.Bounds

            If(bounds.IsNotNull()) {
                val present = bounds.OrThrow()
                val span = Optional(Span(present.Low, present.High))
                Return(Answer(bounds.IsNull(), span, request.Timeout))
            }

            Answer(bounds.IsNull(), Null, request.Timeout)
        }

        val absent = span(Request("a", null, null))

        assertEquals(true, absent.missing)
        assertNull(absent.span)

        val present = span(Request("b", Bounds(1, null), 3.seconds))

        assertEquals(false, present.missing)
        assertEquals(1, present.span?.low)
        assertNull(present.span?.high)
        assertEquals(3.seconds, present.timeout)
    }

    // Reading an absent model fails the program.
    @Test
    fun orThrow() = nullable { client ->
        val low by client.programs.creating(Request, Answer) { request ->
            val bounds = request.Bounds.OrThrow()
            val span = Span(bounds.Low, bounds.High)

            // A model and a composite fill a nullable field as they are, like a builtin.
            var answer by Answer(Literal(true), span, Literal(1.seconds))
            answer = Answer(Literal(false), Optional(span), Optional(Literal(2.seconds)))
            Return(answer)
        }

        val answer = low(Request("a", Bounds(4, 6), null))

        assertEquals(4, answer.span?.low)
        assertEquals(2.seconds, answer.timeout)

        assertFailsWith<NullPointerException> {
            low(Request("b", null, null))
        }
    }

    // A nullable composite crosses both ways, present or absent.
    @Test
    fun composite() = nullable { client ->
        val deadline = Instant.fromEpochSeconds(100, 7)

        assertEquals(deadline, client.find("a", null, deadline).deadline)
        assertNull(client.find("b", null, null).deadline)
    }

    // A defaulted nullable field given as null stays null, a left out one takes its default.
    @Test
    fun defaults() = nullable { client ->
        val paged by client.programs.creating(Request, Pages) { request ->
            val name = request.Name
            val deadline = Literal(Instant.fromEpochSeconds(9))

            // A model is built like a program model. It fills a nullable field as it is, like a
            // composite.
            Pages(
                left = Paged(name),
                given = Paged(name, number = Null, limit = Null, deadline = Null),
                number = Paged(name, Literal(2), limit = Limit(Literal(4)), deadline = deadline),
                earlier = Paged(name, number = Null(Int))
            )
        }

        val result = paged(Request("abc", null, null))

        assertEquals("abc 3 3 1", result.left)
        assertEquals("abc null null null", result.given)
        assertEquals("abc 2 4 9", result.number)
        assertEquals("abc null 0 1", result.earlier)

        // A direct call passes the Kotlin model, its defaults already applied.
        assertEquals("abc null 0 1", client.paged("abc", number = null))
    }

    // A function input built by hand is a program value. A given field keeps its presence,
    // even a builtin or a Null, so a given null differs from a left out one.
    @Test
    fun handBuilt() = nullable { client ->
        val compared by client.programs.creating(Request, Compared) { request ->
            val name = request.Name
            var page by Page(name, Literal(2), Limit(Literal(1)), Null)
            page = Page(name, Optional(Null), Null, Null)

            val given = Optional(Page(name, Null(Int), Null, Null))
            val left = Optional(Page(name, Null, Null, Null))

            Compared(
                text = Optional(page).ToString(),
                given = Optional(page) Equals given,
                left = Optional(page) Equals left
            )
        }

        val result = compared(Request("abc", null, null))

        assertEquals("Page(text=abc, number=null, limit=null, deadline=null)", result.text)
        assertEquals(true, result.given)
        assertEquals(false, result.left)
    }

    // Below an absent model, its nullable models and composites are absent too.
    @Test
    fun absentNested() = nullable { client ->
        val absent by client.programs.creating(Request, Levels) { _ -> Levels(Null) }

        val present by client.programs.creating(Request, Levels) { _ ->
            Levels(Level(Null, Literal(3.seconds)))
        }

        assertNull(absent(Request("a", null, null)).level)

        val level = present(Request("b", null, null)).level

        assertNull(level?.depth)
        assertEquals(3.seconds, level?.timeout)
    }

    // A nullable composite of a program transfer flows inside a program, present or absent.
    @Test
    fun transferComposite() = nullable { client ->
        val timings by client.programs.creating(Request, Timings) { request ->
            val name = request.Name

            // A nullable field of a program transfer takes a bare value or Null, like any other.
            val produced by Produce(Timed) { collector ->
                collector.Emit(Timed(name, Literal(2.seconds)))
                collector.Emit(Timed(name, Null))
                collector.Emit(Timed(name, Optional(Literal(3.seconds))))
            }

            var total by Literal(0.seconds)
            var missing by 0

            For(produced) { _, timed ->
                If(timed.Timeout.IsNull()) {
                    missing += Literal(1)
                }

                total += timed.Timeout.OrElse(Literal(0.seconds))
            }

            Timings(total, missing)
        }

        val result = timings(Request("a", null, null))

        assertEquals(5.seconds, result.total)
        assertEquals(1, result.missing)
    }

    // A program transfer is a program input and output, its nullable composite included.
    @Test
    fun transferOutput() = nullable { client ->
        val echo by client.programs.creating(Timed, Timed) { timed ->
            Timed(timed.Name, timed.Timeout)
        }

        val present = echo(Timed("a", 2.seconds))

        assertEquals("a", present.name)
        assertEquals(2.seconds, present.timeout)
        assertNull(echo(Timed("b", null)).timeout)
    }

    // A program model built in a program takes bare values and Null in its nullable fields.
    @Test
    fun programModel() = nullable { client ->
        val built by client.programs.creating(Request, Answer) { request ->
            val copy = Request(request.Name, Bounds(Literal(1), Null), Null)
            val bounds = copy.Bounds.OrThrow()

            Answer(copy.Timeout.IsNull(), Span(bounds.Low, bounds.High), Null)
        }

        val result = built(Request("a", null, null))

        assertEquals(true, result.missing)
        assertEquals(1, result.span?.low)
        assertNull(result.span?.high)
    }

    // An optional compares and falls back with a bare value or Null. A typed null is called
    // with the companion of its type, like Null(Int) or Null(Duration).
    @Test
    fun optionalArguments() = nullable { client ->
        val checked by client.programs.creating(Request, Checks) { request ->
            val timeout = request.Timeout

            Checks(
                bare = timeout Equals Literal(2.seconds),
                absent = timeout Equals Null,
                typed = Null(Duration) Equals timeout,
                fallback = timeout.OrElse(Null).OrElse(Literal(1.seconds)),
                zero = OrZero(Null),
                three = OrZero(Literal(3)),
                typedZero = OrZero(Null(Int)),
                computed = Null(Int).OrCompute { Literal(5) },
                given = Optional(Literal(7)).OrCompute { Literal(0) },
                generic = Optional(Literal(3)).OrFail()
            )
        }

        val given = checked(Request("a", null, 2.seconds))

        assertEquals(true, given.bare)
        assertEquals(false, given.absent)
        assertEquals(false, given.typed)
        assertEquals(2.seconds, given.fallback)
        assertEquals(0, given.zero)
        assertEquals(3, given.three)
        assertEquals(0, given.typedZero)
        assertEquals(5, given.computed)
        assertEquals(7, given.given)
        assertEquals(3, given.generic)

        val missing = checked(Request("b", null, null))

        assertEquals(false, missing.bare)
        assertEquals(true, missing.absent)
        assertEquals(true, missing.typed)
        assertEquals(1.seconds, missing.fallback)
    }

    // A variable takes Null and values that are not null, like a Kotlin variable of a nullable
    // type. A variable holding a Null that nothing shapes takes Null again.
    @Test
    fun nullVariables() = nullable { client ->
        val set by client.programs.creating(String.adapter, String.adapter) { text ->
            var number by Null(Int)
            var pair by Optional(Literal(1) To Literal(2))
            var returned by Null(String).Let { Return(it) }

            number = Literal(1)
            number = Null
            pair = text.Length To Literal(4)
            returned = Null

            Return(number.ToString() + "," + pair.ToString() + "," + returned.ToString())
        }

        assertEquals("null,(3, 4),null", set("abc"))
    }

    // Null takes the shape of the other branches, like in Kotlin's if (c) x else null, where a
    // value that is not null takes a presence. The Returns of a task share a shape the same way.
    @Test
    fun nullBranches() = nullable { client ->
        val branches by client.programs.creating(String.adapter, String.adapter) { text ->
            val empty by text.Length Equals Literal(0)
            val optional by If(empty) { Optional(text) }.Else { Null }

            val pair by If<OptionalReference<PairReference<IntReference, IntReference>>>(empty) {
                text.Length To Literal(2)
            }.Else {
                Null
            }

            val first by Async {
                If(empty) {
                    Return(Null)
                }

                text.Length
            }

            val last by Async {
                If(empty) {
                    Return(text.Length)
                }

                Null
            }

            Return(
                optional.ToString() + "," + pair.ToString() + "," + first.Await().ToString() +
                    "," + last.Await().ToString()
            )
        }

        assertEquals("null,null,3,null", branches("abc"))
        assertEquals(",(0, 2),null,0", branches(""))
    }

    // A collection takes Null in the shape of its elements, like Kotlin's listOf(null, 1), and a
    // value that is not null where they may be null.
    @Test
    fun nullElements() = nullable { client ->
        val elements by client.programs.creating(String.adapter, String.adapter) { _ ->
            val numbers by MutableListOf(Null(Int), Null, Literal(1))
            val pairs by MutableListOf(Optional(Literal(1) To Literal(2)))
            val map by MutableMapOf(Literal("a") To Null(Int))

            numbers.Add(Null)
            pairs.Add(Literal(3) To Literal(4))
            pairs.Add(Null)
            map[Literal("b")] = Null
            map[Literal("c")] = Literal(1)

            Return(
                numbers.ToString() + "," + pairs.ToString() + "," + map.ToString() + "," +
                    numbers.Contains(Null).ToString()
            )
        }

        val expected = "[null, null, 1, null],[(1, 2), (3, 4), null],{a=null, b=null, c=1},true"
        assertEquals(expected, elements("x"))
    }

    // OrThrow on Null fails the program like Kotlin's null!!, and nothing runs after it.
    @Test
    fun nullOrThrow() = nullable { client ->
        val thrown by client.programs.creating(String.adapter, String.adapter) { text ->
            val nonEmpty by If(text.Length Equals Literal(0)) {
                Null(String)
            }.Else {
                Optional(text)
            }

            val returned: OptionalReference<StringReference> by nonEmpty.Let { Return(it) }
            val value = returned.OrThrow()

            Return(value)
        }

        assertEquals("abc", thrown("abc"))

        assertFailsWith<NullPointerException> {
            thrown("")
        }
    }

    // Null takes the type of its place, like Kotlin's null: a var of a nullable builtin, model,
    // list, map or pair starts from it, and so do the elements of a literal typed by its type
    // argument, the result of a lambda, a default and the branch of a Kotlin if.
    @Test
    fun typedNulls() = nullable { client ->
        val greets = false

        val typed by client.programs.creating(String.adapter, String.adapter) { text ->
            var number: OptionalReference<IntReference> by Null
            var span: OptionalReference<Span.Reference> by Null
            var lengths: OptionalReference<ListReference<IntReference>> by Null
            var counts: OptionalReference<MapReference<StringReference, IntReference>> by Null
            var pair: OptionalReference<PairReference<IntReference, StringReference>> by Null

            val before by number.ToString() + "," + span.ToString() + "," + lengths.ToString() +
                "," + counts.ToString() + "," + pair.ToString()

            number = text.Length
            span = Span(text.Length, Null)
            lengths = ListOf(text.Length)
            counts = MapOf(text To text.Length)
            pair = text.Length To text

            val nulls by ListOf<OptionalReference<IntReference>>(Null, Null)
            val computed by Async<OptionalReference<IntReference>> { Null }
            val chosen: OptionalReference<StringReference> = if (greets) text else Null

            Return(
                before + "|" + number.ToString() + "," + span.ToString() + "," +
                    lengths.ToString() + "," + counts.ToString() + "," + pair.ToString() + "|" +
                    nulls.ToString() + "," + computed.Await().ToString() + "," + Greeting() +
                    "," + chosen.ToString()
            )
        }

        val expected = "null,null,null,null,null|" +
            "3,Span(low=3, high=null),[3],{abc=3},(3, abc)|" +
            "[null, null],null,none,null"

        assertEquals(expected, typed("abc"))
    }

    // A var of a nullable type starts from a value that is not null too, like Kotlin's
    // `var span: Span? = Span(1, null)`, and takes Null later.
    @Test
    fun typedValues() = nullable { client ->
        val typed by client.programs.creating(Boolean.adapter, String.adapter) { cleared ->
            var number: OptionalReference<IntReference> by Literal(1)
            var span: OptionalReference<Span.Reference> by Span(Literal(1), Null)
            var lengths: OptionalReference<ListReference<IntReference>> by ListOf(Literal(2))

            var pair: OptionalReference<PairReference<IntReference, StringReference>>
                by (Literal(3) To Literal("c"))

            If(cleared) {
                number = Null
                span = Null
                lengths = Null
                pair = Null
            }

            val first by number.ToString() + "," + span.ToString()

            first + "," + lengths.ToString() + "," + pair.ToString()
        }

        assertEquals("1,Span(low=1, high=null),[2],(3, c)", typed(false))
        assertEquals("null,null,null,null", typed(true))
    }

    // A client service built with an argument, which its inline functions read.
    @Test
    fun clientServiceArgument() = nullable(NullableClientService(zero = 7)) { client ->
        val checked by client.programs.creating(Request, Checks) { request ->
            Checks(
                bare = Literal(true),
                absent = Literal(false),
                typed = Literal(false),
                fallback = request.Timeout.OrElse(Literal(1.seconds)),
                zero = OrZero(Null),
                three = OrZero(Literal(3)),
                typedZero = OrZero(Null(Int)),
                computed = Literal(0),
                given = Literal(0),
                generic = Literal(0)
            )
        }

        assertEquals(7, checked(Request("a", null, null)).zero)
    }

    // An inline function takes and returns models and composites, nullable or not.
    @Test
    fun inlineModels() = nullable { client ->
        val measured by client.programs.creating(Request, Answer) { request ->
            val bounds by request.Bounds.OrUnit()

            Answer(
                missing = request.Bounds.IsNull(),
                span = Span(bounds.Width(), bounds.High),
                timeout = request.Timeout.OrSecond()
            )
        }

        val given = measured(Request("a", Bounds(2, 7), 3.seconds))

        assertEquals(false, given.missing)
        assertEquals(5 to 7, given.span?.let { it.low to it.high })
        assertEquals(3.seconds, given.timeout)

        val missing = measured(Request("b", null, null))

        assertEquals(true, missing.missing)
        assertEquals(1 to 1, missing.span?.let { it.low to it.high })
        assertEquals(1.seconds, missing.timeout)
    }

    private fun nullable(
        service: NullableClientService = NullableClientService(),
        block: suspend (RemexClient<NullableClientEnvironment>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(NullableServerEnvironment(), transport)
        val client = RemexClient(NullableClientEnvironment(service), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Helpers
///////////////////////////////////////////////////////////////////////////

// The name, or "none" when left out, whose default Null takes the type of the parameter.
@Suppress("TestFunctionName")
private fun BlockScope<*>.Greeting(name: OptionalReference<StringReference> = Null) =
    name.OrElse(Literal("none"))
