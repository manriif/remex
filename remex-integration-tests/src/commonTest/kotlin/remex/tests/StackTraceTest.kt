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
@file:Suppress("TestFunctionName")

package remex.tests

import kotlinx.coroutines.test.runTest
import remex.client.ClientEnvironmentFactory
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.client.invocable.invoke
import remex.client.program.ProgramFrame
import remex.client.program.ProgramStackTrace
import remex.client.program.programStackTrace
import remex.client.stdlib.dsl.IllegalArgumentException
import remex.client.stdlib.dsl.IllegalStateException
import remex.reference.IntReference
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.dsl.First
import remex.tests.lambda.LambdaClientEnvironment
import remex.tests.lambda.LambdaServerEnvironment
import remex.tests.lambda.LambdaServerService
import remex.tests.lambda.dsl.Each
import remex.tests.lambda.dsl.RunStored
import remex.tests.lambda.dsl.RunStoredLater
import remex.tests.lambda.dsl.Store
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

// The expected lines are those of the program statements below, which must stay where they are.
class StackTraceTest {

    // A throwable the program throws gives the line of its statement.
    @Test
    fun thrown() = trace { client ->
        val failing by client.programs.creating {
            Echo("before")
            Throw(IllegalStateException(Literal("boom")))
        }

        val failure = assertFailsWith<IllegalStateException> { failing() }
        assertEquals(listOf(ProgramFrame("failing", FILE, 62)), failure.programFrames())
    }

    // A service function failing gives the line of the statement calling it.
    @Test
    fun called() = trace { client ->
        val calling by client.programs.creating {
            val text by Literal("")
            Echo(First(text).ToString())
        }

        val failure = assertFailsWith<NoSuchElementException> { calling() }
        assertEquals(listOf(ProgramFrame("calling", FILE, 74)), failure.programFrames())
    }

    // Each throwable of the chain keeps the frames the program raised it in, like the stack trace
    // a Kotlin throwable keeps once created.
    @Test
    fun cause() = trace { client ->
        val wrapping by client.programs.creating {
            Try {
                Throw(IllegalStateException(Literal("inner")))
            }.Catch(IllegalStateException) { throwable ->
                Throw(IllegalArgumentException(Literal("outer"), cause = throwable))
            }
        }

        val failure = assertFailsWith<IllegalArgumentException> { wrapping() }
        val cause = failure.cause

        assertEquals(listOf(ProgramFrame("wrapping", FILE, 89)), failure.programFrames())
        assertEquals(listOf(ProgramFrame("wrapping", FILE, 87)), cause?.programFrames())
    }

    // A task is a frame of its own, called from the statement launching it.
    @Test
    fun task() = trace { client ->
        val launching by client.programs.creating {
            val job by Launch {
                Throw(IllegalStateException(Literal("task")))
            }

            job.Join()
        }

        val failure = assertFailsWith<IllegalStateException> { launching() }

        val frames = listOf(
            ProgramFrame("launching", FILE, 105),
            ProgramFrame("launching", FILE, 104)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A function writing program statements is a frame of its own, called from the line using it.
    @Test
    fun function() = trace { client ->
        val checking by client.programs.creating {
            RequirePositive(Literal(-1))
        }

        val failure = assertFailsWith<IllegalArgumentException> { checking() }

        val frames = listOf(
            ProgramFrame("RequirePositive", FILE, 378),
            ProgramFrame("checking", FILE, 125)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A function taking the scope as a context is a frame of its own too.
    @Test
    fun contextFunction() = trace { client ->
        val bounding by client.programs.creating {
            RequireAtMost(Literal(3), Literal(2))
        }

        val failure = assertFailsWith<IllegalArgumentException> { bounding() }

        val frames = listOf(
            ProgramFrame("RequireAtMost", FILE, 398),
            ProgramFrame("bounding", FILE, 142)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A program another one invokes is a frame of its own, called from the line invoking it.
    @Test
    fun invoked() = trace { client ->
        val inner by client.programs.creating {
            Throw(IllegalStateException(Literal("inner")))
        }

        val outer by client.programs.creating {
            inner()
        }

        val failure = assertFailsWith<IllegalStateException> { outer() }

        val frames = listOf(
            ProgramFrame("inner", FILE, 159),
            ProgramFrame("outer", FILE, 163)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A lambda a service function calls is a frame of its own, called from the line calling the
    // function.
    @Test
    fun lambda() = traceLambdas { client ->
        val summing by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Each(count) { number ->
                If(number Equals Literal(2)) {
                    Throw(IllegalStateException(Literal("two")))
                }

                total += number
            }

            Return(total)
        }

        val failure = assertFailsWith<IllegalStateException> { summing(3) }

        val frames = listOf(
            ProgramFrame("summing", FILE, 185),
            ProgramFrame("summing", FILE, 183)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A lambda a service function keeps is called from the call running it, not the one passing it.
    @Test
    fun keptLambda() = traceLambdas { client ->
        val storing by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            Store {
                Throw(IllegalStateException(Literal("stored")))
            }

            Echo("between")
            RunStored()
        }

        val failure = assertFailsWith<IllegalStateException> { storing(1) }

        val frames = listOf(
            ProgramFrame("storing", FILE, 209),
            ProgramFrame("storing", FILE, 213)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A suspending function calling a kept lambda once it resumed is the call running it, as the
    // only one in progress.
    @Test
    fun keptLambdaLater() = traceLambdas { client ->
        val resuming by client.programs.creating(Int.adapter, Int.adapter) { _ ->
            Store {
                Throw(IllegalStateException(Literal("resumed")))
            }

            Echo("between")
            RunStoredLater()
        }

        val failure = assertFailsWith<IllegalStateException> { resuming(1) }

        val frames = listOf(
            ProgramFrame("resuming", FILE, 232),
            ProgramFrame("resuming", FILE, 236)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A flow runs when collected, like a Kotlin flow, so its frame is called from the collection.
    @Test
    fun flow() = trace { client ->
        val producing by client.programs.creating {
            val numbers = Produce(Int.adapter) {
                Throw(IllegalStateException(Literal("produced")))
            }

            Echo("between")
            For(numbers) { _, _ -> }
        }

        val failure = assertFailsWith<IllegalStateException> { producing() }

        val frames = listOf(
            ProgramFrame("producing", FILE, 254),
            ProgramFrame("producing", FILE, 258)
        )

        assertEquals(frames, failure.programFrames())
    }

    // Statements inside Kotlin code of a body, like an if in a forEach, tell their own lines.
    @Test
    fun kotlinCode() = trace { client ->
        val looping by client.programs.creating {
            listOf(1, 2).forEach { value ->
                if (value == 2) {
                    Throw(IllegalStateException(Literal("second")))
                }
            }
        }

        val failure = assertFailsWith<IllegalStateException> { looping() }
        assertEquals(listOf(ProgramFrame("looping", FILE, 277)), failure.programFrames())
    }

    // A lambda a function runs is a frame of its own, called from the line running it.
    @Test
    fun runLambda() = trace { client ->
        val repeating by client.programs.creating {
            Twice {
                Throw(IllegalStateException(Literal("twice")))
            }
        }

        val failure = assertFailsWith<IllegalStateException> { repeating() }

        val frames = listOf(
            ProgramFrame("repeating", FILE, 291),
            ProgramFrame("Twice", FILE, 383),
            ProgramFrame("repeating", FILE, 290)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A property writing statements is a frame of its own, named like a Kotlin getter.
    @Test
    fun property() = trace { client ->
        val reading by client.programs.creating {
            Echo(Refused.ToString())
        }

        val failure = assertFailsWith<IllegalStateException> { reading() }

        val frames = listOf(
            ProgramFrame("getRefused", FILE, 391),
            ProgramFrame("reading", FILE, 310)
        )

        assertEquals(frames, failure.programFrames())
    }

    // An exception that no program raised carries no trace.
    @Test
    fun noTrace() {
        assertNull(Exception("local").programStackTrace)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // An exception carries one trace, which programStackTrace reads.
    private fun Throwable.programFrames(): List<ProgramFrame> {
        val trace = suppressedExceptions.filterIsInstance<ProgramStackTrace>().single()

        assertSame(trace, programStackTrace)
        return trace.frames
    }

    private fun trace(block: suspend (RemexClient<RoundTripClientEnvironment>) -> Unit) =
        trace(RoundTripClientEnvironment(), RoundTripServerEnvironment(), block)

    private fun traceLambdas(block: suspend (RemexClient<LambdaClientEnvironment>) -> Unit) =
        trace(LambdaClientEnvironment(), LambdaServerEnvironment { LambdaServerService() }, block)

    private fun <Services> trace(
        clientFactory: ClientEnvironmentFactory<Services>,
        serverEnvironment: ServerEnvironmentDefinition<Unit>,
        block: suspend (RemexClient<Services>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(serverEnvironment, transport)
        val client = RemexClient(clientFactory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    private companion object {

        const val FILE = "StackTraceTest.kt"
    }
}

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

context(_: RoundTripClientEnvironment)
private fun BlockScope<Unit>.RequirePositive(value: IntReference) {
    If(value LessThan Literal(0)) {
        Throw(IllegalArgumentException(Literal("negative")))
    }
}

private fun BlockScope<Unit>.Twice(block: BlockScope<Unit>.() -> Unit) {
    block()
    block()
}

context(_: RoundTripClientEnvironment)
private val BlockScope<Unit>.Refused: IntReference
    get() {
        Echo("reading")
        Throw(IllegalStateException(Literal("refused")))
    }

context(scope: BlockScope<Unit>, _: RoundTripClientEnvironment)
private fun RequireAtMost(value: IntReference, limit: IntReference) {
    with(scope) {
        If(value GreaterThan limit) {
            Throw(IllegalArgumentException(Literal("too large")))
        }
    }
}
