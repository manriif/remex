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
package remex.tests.objects

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.NoWhenBranchMatchedException
import remex.reference.OptionalReference
import remex.server.RemexServer
import remex.stdlib.StdlibFaults
import remex.tests.TestTransport
import remex.tests.objects.dsl.Code
import remex.tests.objects.dsl.Describe
import remex.tests.objects.dsl.DescribeBind
import remex.tests.objects.dsl.DescribeEncoding
import remex.tests.objects.dsl.DescribePrefix
import remex.tests.objects.dsl.DescribeReadWrite
import remex.tests.objects.dsl.Is
import remex.tests.objects.dsl.Literal
import remex.tests.objects.dsl.Mode
import remex.tests.objects.dsl.Named
import remex.tests.objects.dsl.Number
import remex.tests.objects.dsl.Outcome
import remex.tests.objects.dsl.ResultCodeReference
import remex.tests.objects.dsl.Signal
import remex.tests.objects.dsl.SignalReference
import remex.tests.objects.dsl.Stopped
import remex.tests.objects.dsl.Strongest
import remex.tests.objects.dsl.Tone
import remex.tests.objects.dsl.ValueEncoding
import remex.tests.objects.dsl.When
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class ResultTest {

    // A sealed hierarchy of objects crosses as the position of its object, both ways.
    @Test
    fun directCalls() = results { client ->
        assertSame(ResultCode.ERROR.RETRY, client.code(513))
        assertSame(ResultCode.ERROR, client.code(1))
        assertEquals("TIMEOUT", client.describe(ResultCode.BUSY.TIMEOUT))
        assertSame(ResultCode.BUSY, client.outcome(5).code)
    }

    // Is takes what its value stands for, like Kotlin's is: a companion its whole class.
    @Test
    fun isChecks() = results { client ->
        val checks by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)

            val error by If(code Is ResultCode.ERROR) { Literal("error") }.Else { Literal("-") }
            val retry by If(code Is ResultCode.ERROR.RETRY) { Literal("retry") }
                .Else { Literal("-") }

            val primary by If(code Equals Literal(ResultCode.ERROR)) { Literal("primary") }
                .Else { Literal("-") }

            Return(error + Literal(",") + retry + Literal(",") + primary)
        }

        assertEquals("error,-,primary", checks(1))
        assertEquals("error,retry,-", checks(513))
        assertEquals("-,-,-", checks(5))
    }

    // A when jumps by the object: Equals takes the value, Is what it stands for.
    @Test
    fun subjectWhen() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)

            val label by When(code) {
                Equals(ResultCode.ERROR) { Literal("primary error") }
                Is(ResultCode.ERROR) { Literal("extended error") }
                Is(ResultCode.BUSY, ResultCode.OK) { code.ToString() }
            }.Else {
                Literal("other")
            }

            Return(label + Literal(" ") + code.Number.ToString() + Literal(" ") + Describe(code))
        }

        assertEquals("primary error 1 ERROR", labels(1))
        assertEquals("extended error 769 SNAPSHOT", labels(769))
        assertEquals("TIMEOUT 773 TIMEOUT", labels(773))
        assertEquals("OK 0 OK", labels(0))
    }

    // A model field holds an object like a function result does.
    @Test
    fun modelField() = results { client ->
        val field by client.programs.creating(Int.adapter, String.adapter) { value ->
            val outcome by Outcome(value)
            val busy by If(outcome.Code Is ResultCode.BUSY) { outcome.Message }.Else { Literal("") }

            Return(busy)
        }

        assertEquals("code 773", field(773))
        assertEquals("", field(1))
    }

    // Two hierarchies in one service, each with its own When.
    @Test
    fun twoHierarchies() = results { client ->
        val modes by client.programs.creating(Int.adapter, String.adapter) { value ->
            val mode by Mode(Code(value))

            val label by When(mode) {
                Is(Mode.Read) { Literal("read") }
            }.Else {
                Literal("write")
            }

            Return(label)
        }

        assertEquals("read", modes(5))
        assertEquals("write", modes(0))
    }

    // A branch In tests the object in its place, like Kotlin's in, so an earlier one wins.
    @Test
    fun subjectIn() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)
            val waiting by ListOf(Literal(ResultCode.BUSY.TIMEOUT))

            val label by When(code) {
                In(waiting) { Literal("waiting") }
                Is(ResultCode.BUSY, ResultCode.OK) { Literal("fine") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)
            val stops by ListOf(Literal(Signal.Stop))

            val label by When(signal) {
                In(stops) { Literal("stop") }
            }.Else {
                Literal("go")
            }

            Return(label)
        }

        assertEquals("waiting", labels(773))
        assertEquals("fine", labels(5))
        assertEquals("fine", labels(0))
        assertEquals("other", labels(1))
        assertEquals("stop", signals(15))
        assertEquals("go", signals(9))
        assertEquals("go", signals(1))
    }

    // A hierarchy a composite maps crosses as its code, with the same narrowing.
    @Test
    fun mappedHierarchy() = results { client ->
        assertSame(Signal.Stop.Kill, client.signal(9))

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)

            val label by When(signal) {
                Equals(Signal.Stop) { Literal("stop") }
                Is(Signal.Stop) { Literal("stopped") }
            }.Else {
                Literal("other")
            }

            val stopping by If(signal Is Signal.Stop) { Literal("yes") }.Else { Literal("no") }
            val hangup by If(signal Equals Literal(Signal.Hangup)) { Literal("!") }
                .Else { Literal("") }

            Return(label + Literal(" ") + stopping + hangup)
        }

        assertEquals("stop yes", signals(15))
        assertEquals("stopped yes", signals(9))
        assertEquals("other no!", signals(1))
    }

    // A when that takes every object gives its value without an else, like Kotlin's. A companion
    // stands for its whole class with Is, and for itself alone with Equals.
    @Test
    fun exhaustiveWhen() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)

            val label by When(code) {
                Is(ResultCode.ERROR) { Literal("error") }
                Equals(ResultCode.BUSY, ResultCode.BUSY.TIMEOUT) { Literal("busy") }
                Is(ResultCode.OK) { Literal("ok") }
            }

            val mode by When(Mode(code)) {
                Is(Mode.Read) { Literal("read") }
                Is(Mode.Write) { Literal("write") }
            }

            Return(label + Literal(" ") + mode)
        }

        // A hierarchy that a composite maps, and a value that may be null.
        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)

            val label by When(signal) {
                Is(Signal.Stop) { Literal("stop") }
                Is(Signal.Hangup) { Literal("hangup") }
            }

            val present by When(Optional(signal)) {
                Is(Null) { Literal("none") }
                Equals(Signal.Stop, Signal.Stop.Kill, Signal.Hangup) { Literal("some") }
            }

            Return(label + Literal(" ") + present)
        }

        val absent by client.programs.creating(Int.adapter, String.adapter) { value ->
            var code: OptionalReference<ResultCodeReference> by Null
            var signal: OptionalReference<SignalReference> by Null

            If(value GreaterThan Literal(0)) {
                code = Code(value)
                signal = Signal(value)
            }

            val label by When(code) {
                Is(Null) { Literal("none") }
                Is(ResultCode.ERROR, ResultCode.BUSY, ResultCode.OK) { Literal("code") }
            }

            val mapped by When(signal) {
                Is(Signal.Stop, Signal.Hangup) { Literal("signal") }
                Is(Null) { Literal("none") }
            }

            Return(label + Literal(" ") + mapped)
        }

        assertEquals("error read", labels(769))
        assertEquals("busy read", labels(5))
        assertEquals("ok write", labels(0))
        assertEquals("stop some", signals(9))
        assertEquals("hangup some", signals(1))
        assertEquals("none none", absent(0))
        assertEquals("code signal", absent(1))
    }

    // A branch with a guard is tested in its place, and leaves its object to the branches below
    // when the guard does not hold.
    @Test
    fun guards() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val code by Code(value)
            val waiting by ListOf(Literal(ResultCode.BUSY.TIMEOUT))
            val large by value GreaterThan Literal(700)

            val label by When(code) {
                Is(ResultCode.ERROR).If(large) { Literal("large error") }
                Equals(ResultCode.ERROR).If(!large) { Literal("primary error") }
                In(waiting).If(large) { Literal("waiting") }
                ElseIf(value Equals Literal(513)) { Literal("retry") }
                Is(ResultCode.ERROR, ResultCode.BUSY, ResultCode.OK) { Literal("other") }
            }

            Return(label)
        }

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val signal by Signal(code)
            val kill by code Equals Literal(9)

            val label by When(Optional(signal)) {
                Is(Signal.Stop).If(kill) { Literal("kill") }
                Equals(Signal.Stop).If(!kill) { Literal("stop") }
                Is(Null).If(kill) { Literal("never") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        assertEquals("large error", labels(769))
        assertEquals("primary error", labels(1))
        assertEquals("waiting", labels(773))
        assertEquals("retry", labels(513))
        assertEquals("other", labels(5))
        assertEquals("kill", signals(9))
        assertEquals("stop", signals(15))
        assertEquals("other", signals(1))
    }

    // A guard follows several objects, of a hierarchy and of one that a composite maps. The
    // branch is taken when any of them matches and the guard holds.
    @Test
    fun guardedSeveral() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { value ->
            val large by value GreaterThan Literal(700)

            val label by When(Code(value)) {
                Is(ResultCode.ERROR, ResultCode.OK).If(large) { Literal("large error") }
                Equals(ResultCode.OK, ResultCode.BUSY).If(!large) { Literal("small") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            val kill by code Equals Literal(9)

            val label by When(Signal(code)) {
                Is(Signal.Hangup, Signal.Stop).If(kill) { Literal("killed") }
                Equals(Signal.Hangup, Signal.Stop).If(!kill) { Literal("left") }
            }.Else {
                Literal("other")
            }

            Return(label)
        }

        assertEquals("large error", labels(769))
        assertEquals("small", labels(5))
        assertEquals("small", labels(0))
        assertEquals("other", labels(513))
        assertEquals("other", labels(773))
        assertEquals("killed", signals(9))
        assertEquals("left", signals(15))
        assertEquals("left", signals(1))
    }

    // A when that leaves an object out must take an else. Equals takes a companion alone. The
    // compiler reports the branches that the source shows, so a Kotlin loop writes these, which
    // only the client then checks.
    @Test
    fun uncovered() = results { client ->
        val codes by client.programs.creating(Int.adapter, String.adapter) { value ->
            val label by When(Code(value)) {
                Equals(ResultCode.ERROR) { Literal("error") }
                listOf(ResultCode.BUSY, ResultCode.OK).forEach { Is(it) { Literal("other") } }
            }

            Return(label)
        }

        val signals by client.programs.creating(Int.adapter, String.adapter) { code ->
            When(Optional(Signal(code))) {
                listOf(Signal.Stop).forEach { Is(it) { Echo("stop") } }
            }

            Return(Literal("done"))
        }

        val missing = assertFailsWith<IllegalStateException> { codes(0) }
        val mapped = assertFailsWith<IllegalStateException> { signals(0) }

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for RETRY, SNAPSHOT, or an Else",
            missing.message
        )

        assertEquals(
            "The When must cover every value of its subject, like Kotlin's when. Add a branch " +
                    "for Hangup, Null, or an Else",
            mapped.message
        )
    }

    // A composite maps its objects to what it likes, so the mapper of a newer server may give a
    // value that stands for no object of the client. A when that covers every object then finds
    // no branch, and fails like Kotlin's.
    @Test
    fun unmatchedWhen() = results { client ->
        val labels by client.programs.creating(Int.adapter, String.adapter) { code ->
            val label by When(Tone(code)) {
                Is(Tone.Low) { Literal("low") }
                Is(Tone.High) { Literal("high") }
            }

            Return(label)
        }

        val caught by client.programs.creating(Int.adapter, String.adapter) { code ->
            var label by "none"

            Try<Unit> {
                When(Tone(code)) {
                    Equals(Tone.Low, Tone.High) { label = Literal("known") }
                }
            }.Catch(NoWhenBranchMatchedException) { failure ->
                label = failure.Message OrElse Literal("no message")
            }

            Return(label)
        }

        // The programs are built with the values that the client knows.
        assertEquals("low", labels(1))
        assertEquals("known", caught(2))

        ToneMapper.shift = 10

        try {
            val failure = assertFailsWith<RuntimeException> { labels(1) }

            assertEquals("No branch of a When matched its subject", failure.message)
            assertEquals("No branch of a When matched its subject", caught(2))

            // Kotlin's own exception where Kotlin gives it, on the JVM and JS.
            val model = remex.stdlib.NoWhenBranchMatchedException(failure.message)
            val rebuilt = object : StdlibFaults {}.noWhenBranchMatchedException(model, null)

            assertEquals(rebuilt::class, failure::class)
        } finally {
            ToneMapper.shift = 0
        }
    }

    // A subtype of a composite crosses through its mapper, and fills what takes the composite,
    // like Kotlin.
    @Test
    fun compositeSubtypes() = results { client ->
        assertSame(Signal.Stop.Kill, client.strongest())
        assertEquals("Kill", client.stopped(Signal.Stop.Kill))
        assertEquals("Kill 3", client.killed(Signal.Stop.Kill, 3))

        val names by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val kill = Literal(Signal.Stop.Kill)
            val strongest by Strongest()

            Return(Stopped(kill) + Named(kill) + Named(strongest) + Stopped(strongest))
        }

        assertEquals("KillKillKillKill", names(0))
    }

    // A subtype of a hierarchy of objects crosses as the objects of its root, and fills what
    // takes the root, through any of its sealed supertypes.
    @Test
    fun sealedObjectSubtypes() = results { client ->
        assertSame(Encoding.Utf8, client.valueEncoding())
        assertEquals("None", client.describeReadWrite(Prefix.None))
        assertEquals("Utf16", client.describeBind(Encoding.Utf16))

        val described by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val none = Literal(Prefix.None)
            val utf16 = Literal(Encoding.Utf16)
            val value by ValueEncoding()
            val utf8 by If(value Is Encoding.Utf8) { Literal("!") }.Else { Literal("?") }

            Return(
                DescribePrefix(none) + DescribeReadWrite(none) + DescribeEncoding(utf16) +
                        DescribeBind(utf16) + DescribeEncoding(value) + utf8
            )
        }

        assertEquals("NoneNoneUtf16Utf16Utf8!", described(0))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun results(block: suspend (RemexClient<ResultClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(ResultServerEnvironment(), transport)
            val client = RemexClient(ResultClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
