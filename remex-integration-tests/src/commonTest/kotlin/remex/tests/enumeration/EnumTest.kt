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
package remex.tests.enumeration

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.Literal
import remex.client.dsl.Name
import remex.client.invocable.await
import remex.client.invocable.call
import remex.client.invocable.invoke
import remex.client.stdlib.dsl.InWholeSeconds
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.enumeration.dsl.Accept
import remex.tests.enumeration.dsl.Choose
import remex.tests.enumeration.dsl.LevelRefused
import remex.tests.enumeration.dsl.Levels
import remex.tests.enumeration.dsl.Next
import remex.tests.enumeration.dsl.Report
import remex.tests.enumeration.dsl.Weight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds

class EnumTest {

    // An enum crosses as itself in direct calls, nullable, in a list and in a model.
    @Test
    fun direct() = enums { client ->
        assertEquals(Level.High, client.next(Level.Medium))
        assertEquals(Level.Low, client.next(Level.High))
        assertEquals("none", client.describe(null))
        assertEquals("Medium", client.describe(Level.Medium))
        assertEquals(Level.entries, client.levels())
        assertEquals(30, client.weight(Level.High))

        val report = client.report(Level.Low)

        assertEquals(Level.Low, report.level)
        assertEquals(Level.entries, report.all)
        assertEquals(null, report.missing)
    }

    // Programs write entries, compare them and branch on them, like a when without subject.
    @Test
    fun programs() = enums { client ->
        val grade by client.programs.creating(Int.adapter, Graded) { _ ->
            val level by Next(Literal(Level.Low))

            val label by When {
                (level Is Level.Medium) { Literal("medium") }
                (level Is Level.High) { Literal("high") }
            }.Else {
                Literal("low")
            }

            Return(Graded(level, label + level.Ordinal.ToString() + level.Weight().ToString()))
        }

        val graded = grade(0)

        assertEquals(Level.Medium, graded.level)
        assertEquals("medium120", graded.label)
    }

    // A when on the enum jumps by its entry, entries sharing a branch like Kotlin's A, B ->.
    @Test
    fun subjectWhen() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low, Level.Medium) { level.Name }
                }.Else {
                    Literal("top")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("Low,Medium,top,", labels(0))
    }

    // A when on a null enum takes its else branch, like one on a null sealed value.
    @Test
    fun nullableWhen() = enums { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val report by Report(Literal(Level.Medium))

            val missing by When(report.Missing) {
                Is(Level.Low) { Literal("low") }
            }.Else {
                Literal("none")
            }

            val present by When(report.Level) {
                Is(Level.Medium) { Literal("medium") }
            }.Else {
                Literal("other")
            }

            Return(missing + "/" + present)
        }

        assertEquals("none/medium", described(0))
    }

    // A branch In tests the entry in its place, like Kotlin's in, so an earlier one wins.
    @Test
    fun subjectIn() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val allowed by ListOf(Literal(Level.Medium), Literal(Level.High))
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.High) { Literal("high") }
                    In(allowed) { Literal("allowed") }
                    Is(Level.Medium, Level.Low) { Literal("low") }
                }.Else {
                    Literal("none")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("low,allowed,high,", labels(0))
    }

    // A call between two branches runs only when no branch before it is taken, so the branches
    // after it jump from a new switch. A call in an In argument runs there too.
    @Test
    fun branchCalls() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low) { Literal("low") }
                    In(ListOf(Accept(Literal(Level.Medium)))) { level.Weight().ToString() }
                    Is(Level.High) { Literal("high") }
                }.Else {
                    Literal("none")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        // Accept refuses the highest level, which the branch before the call takes.
        val reopened by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.High) { Literal("high") }
                    val accepted = Accept(level)
                    Is(Level.Medium) { accepted.Name }
                }.Else {
                    Literal("low")
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        // Accept refuses the highest level, which the branch before it takes.
        val refused by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val label by When(Literal(Level.Low)) {
                Is(Level.Low) { Literal("low") }
                In(ListOf(Accept(Literal(Level.High)))) { Literal("refused") }
            }.Else {
                Literal("none")
            }

            Return(label)
        }

        assertEquals("low,20,high,", labels(0))
        assertEquals("low,Medium,high,", reopened(0))
        assertEquals("low", refused(0))
    }

    // A lambda takes an enum and gives one back.
    @Test
    fun lambdaResult() = enums { client ->
        val chosen by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val levels by Choose { level ->
                val chosen by When(level) {
                    Is(Level.High) { Literal(Level.Low) }
                }.Else {
                    level
                }

                chosen
            }

            Return(levels.ToString())
        }

        assertEquals("[Low, Medium, Low]", chosen(0))
    }

    // A when that takes every entry gives its value without an else, like Kotlin's. A null
    // subject has its own branch, which counts among those that cover it.
    @Test
    fun exhaustiveWhen() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low, Level.Medium) { Literal("calm") }
                    Is(Level.High) { Literal("alert") }
                }

                // A statement covers every entry too, and runs the branch of its subject.
                When(level) {
                    Is(Level.Low) { text += Literal("-") }
                    Is(Level.Medium, Level.High) { text += Literal("+") }
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val report by Report(Literal(Level.Medium))

            val missing by When(report.Missing) {
                Is(Level.Low, Level.Medium, Level.High) { Literal("some") }
                Is(Null) { Literal("none") }
            }

            val present by When(Optional(report.Level)) {
                Is(Null) { Literal("none") }
                Is(Level.Medium) { Literal("medium") }
                Is(Level.Low, Level.High) { Literal("other") }
            }

            Return(missing + "/" + present)
        }

        assertEquals("-calm,+calm,+alert,", labels(0))
        assertEquals("none/medium", described(0))
    }

    // A branch with a guard is tested in its place, and leaves its entry to the branches below
    // when the guard does not hold. An ElseIf tests a condition alone.
    @Test
    fun guards() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { limit ->
            val medium by ListOf(Literal(Level.Medium))
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low).If(limit GreaterThan Literal(5)) { Literal("low over") }
                    Is(Level.Low) { Literal("low") }
                    ElseIf(limit GreaterThan Literal(9)) { Literal("far over") }
                    In(medium).If(limit Equals Literal(7)) { Literal("seven") }
                    Is(Level.Medium, Level.High) { level.Name }
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        // The guard of a null subject, then its own branch.
        val missing by client.programs.creating(Int.adapter, String.adapter) { limit ->
            val report by Report(Literal(Level.Medium))

            val label by When(report.Missing) {
                Is(Null).If(limit GreaterThan Literal(5)) { Literal("none over") }
                Is(Null) { Literal("none") }
            }.Else {
                Literal("some")
            }

            Return(label)
        }

        assertEquals("low,Medium,High,", labels(0))
        assertEquals("low over,Medium,High,", labels(6))
        assertEquals("low over,seven,High,", labels(7))
        assertEquals("low over,far over,far over,", labels(10))
        assertEquals("none", missing(0))
        assertEquals("none over", missing(6))
    }

    // A guard follows several conditions, which Kotlin's when cannot write. The branch is taken
    // when any of them matches and the guard holds.
    @Test
    fun guardedSeveral() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { limit ->
            val low by ListOf(Literal(Level.Low))
            val high by ListOf(Literal(Level.High))
            var text by ""

            For(Levels()) { _, level ->
                val label by When(level) {
                    Is(Level.Low, Level.High).If(limit GreaterThan Literal(5)) { Literal("edge") }
                    In(low, high).If(limit Equals Literal(3)) { Literal("three") }
                }.Else {
                    level.Name
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("Low,Medium,High,", labels(0))
        assertEquals("three,Medium,three,", labels(3))
        assertEquals("edge,Medium,edge,", labels(6))
    }

    // A guard runs only when its branch matches, so the function it calls does too.
    @Test
    fun lazyGuard() = enums { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var text by ""

            For(Levels()) { _, level ->
                // Accept refuses the highest level, which the guard of another entry never asks.
                val label by When(level) {
                    Is(Level.Low).If(Accept(level) Is Level.Low) { Literal("accepted") }
                    Is(Level.Medium).If(Accept(level) Is Level.Low) { Literal("never") }
                }.Else {
                    level.Name
                }

                text = text + label + Literal(",")
            }

            Return(text)
        }

        assertEquals("accepted,Medium,High,", labels(0))
    }

    // A when that leaves an entry out must take an else, as a statement too, and a branch
    // without body is no branch. The compiler reports the branches that the source shows, so a
    // Kotlin loop writes these, which only the client then checks.
    @Test
    fun uncovered() = enums { client ->
        val expression by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val level by Next(Literal(Level.Low))

            val label by When(level) {
                listOf(Level.Low).forEach { Is(it) { Literal("low") } }
                Is(Level.High).If(level Is Level.High) { Literal("high") }
            }

            Return(label)
        }

        val statement by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val report by Report(Literal(Level.Medium))

            When(report.Missing) {
                Level.entries.forEach { Is(it) { Echo("some") } }
            }

            Return(Literal("done"))
        }

        val unguarded by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val level by Next(Literal(Level.Low))

            When(level) {
                val _ = Is(Level.Low)
                Is(Level.High) { Echo("high") }
            }.Else {
                Echo("other")
            }

            Return(Literal("done"))
        }

        val missing = assertFailsWith<IllegalStateException> { expression(0) }
        val absent = assertFailsWith<IllegalStateException> { statement(0) }
        val bodiless = assertFailsWith<IllegalStateException> { unguarded(0) }

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Medium, High, or an Else",
            missing.message
        )

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Null, or an Else",
            absent.message
        )

        assertEquals(
            "A branch of a When has no body. Give it one, or a guard and a body with If",
            bodiless.message
        )
    }

    // A when that ends its program is completed like any other, once the program ends.
    @Test
    fun lastStatement() = enums { client ->
        val whole by client.programs.creating {
            val level by Next(Literal(Level.Low))

            When(level) {
                Is(Level.Low, Level.High) { Echo("edge") }
                Is(Level.Medium) { Echo("medium") }
            }
        }

        // A Kotlin loop writes the branch, so only the client checks it.
        val partial by client.programs.creating {
            val level by Next(Literal(Level.Low))

            When(level) {
                listOf(Level.Medium).forEach { Is(it) { Echo("medium") } }
            }
        }

        val call = whole.call()
        val missing = assertFailsWith<IllegalStateException> { partial() }

        call.await()
        assertEquals(listOf("medium"), call.echoes.toList())

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Low, High, or an Else",
            missing.message
        )
    }

    // A fault holds an enum, read back by a direct call and by a program catching it.
    @Test
    fun faultField() = enums { client ->
        val failure = assertFailsWith<LevelRefusedException> { client.accept(Level.High) }

        assertEquals(Level.High, failure.level)
        assertEquals(3.seconds, failure.retry)
        assertEquals("too high", failure.message)

        val caught by client.programs.creating(Int.adapter, String.adapter) { _ ->
            var label by "none"

            Try {
                val _ = Accept(Literal(Level.High))
            }.Catch(LevelRefused) { throwable ->
                val error by throwable
                label = error.Data.Level.Name + Literal(" ") + error.Data.Message +
                        Literal(" ") + error.Data.Retry.InWholeSeconds.ToString()
            }

            Return(label)
        }

        assertEquals("High too high 3", caught(0))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun enums(block: suspend (RemexClient<EnumClientEnvironment>) -> Unit) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(EnumServerEnvironment { EnumServerService() }, transport)
        val client = RemexClient(EnumClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
