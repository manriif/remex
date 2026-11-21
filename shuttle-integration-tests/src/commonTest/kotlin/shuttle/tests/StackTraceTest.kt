package shuttle.tests

import kotlinx.coroutines.test.runTest
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.dsl.BlockScope
import shuttle.client.program.ProgramFrame
import shuttle.client.program.ProgramStackTrace
import shuttle.client.stdlib.dsl.IllegalArgumentException
import shuttle.client.stdlib.dsl.IllegalStateException
import shuttle.reference.IntReference
import shuttle.server.ServerEnvironmentFactory
import shuttle.server.ShuttleServer
import shuttle.tests.dsl.First
import shuttle.tests.lambda.LambdaClientEnvironment
import shuttle.tests.lambda.LambdaServerEnvironment
import shuttle.tests.lambda.LambdaServerService
import shuttle.tests.lambda.dsl.Each
import shuttle.tests.lambda.dsl.RunStored
import shuttle.tests.lambda.dsl.RunStoredLater
import shuttle.tests.lambda.dsl.Store
import shuttle.transport.Connection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The expected lines are those of the program statements below, which must stay where they are.
class StackTraceTest {

    // A throwable the program throws gives the line of its statement.
    @Test
    fun thrown() = trace { client ->
        val failing by client.programs.creating {
            Echo("before")
            Throw(IllegalStateException(Literal("boom")))
        }

        val failure = assertFailsWith<IllegalStateException> { failing(Unit) }
        assertEquals(listOf(ProgramFrame("failing", FILE, 36)), failure.programFrames())
    }

    // A service function failing gives the line of the statement calling it.
    @Test
    fun called() = trace { client ->
        val calling by client.programs.creating {
            val text by Literal("")
            Echo(First(text).ToString())
        }

        val failure = assertFailsWith<NoSuchElementException> { calling(Unit) }
        assertEquals(listOf(ProgramFrame("calling", FILE, 48)), failure.programFrames())
    }

    // Each throwable of the chain keeps the frames the program raised it in, like the stack trace
    // a Kotlin throwable keeps once created.
    @Test
    fun cause() = trace { client ->
        val wrapping by client.programs.creating {
            Try<Unit> {
                Throw(IllegalStateException(Literal("inner")))
            }.Catch(IllegalStateException) { throwable ->
                Throw(IllegalArgumentException(Literal("outer"), cause = throwable))
            }
        }

        val failure = assertFailsWith<IllegalArgumentException> { wrapping(Unit) }
        val cause = failure.cause

        assertEquals(listOf(ProgramFrame("wrapping", FILE, 63)), failure.programFrames())
        assertEquals(listOf(ProgramFrame("wrapping", FILE, 61)), cause?.programFrames())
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

        val failure = assertFailsWith<IllegalStateException> { launching(Unit) }

        val frames = listOf(
            ProgramFrame("launching", FILE, 79),
            ProgramFrame("launching", FILE, 78)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A function writing program statements is a frame of its own, called from the line using it.
    @Test
    fun function() = trace { client ->
        val checking by client.programs.creating {
            RequirePositive(Literal(-1))
        }

        val failure = assertFailsWith<IllegalArgumentException> { checking(Unit) }

        val frames = listOf(
            ProgramFrame("RequirePositive", FILE, 341),
            ProgramFrame("checking", FILE, 99)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A function taking the scope as a context is a frame of its own too.
    @Test
    fun contextFunction() = trace { client ->
        val bounding by client.programs.creating {
            RequireAtMost(Literal(3), Literal(2))
        }

        val failure = assertFailsWith<IllegalArgumentException> { bounding(Unit) }

        val frames = listOf(
            ProgramFrame("RequireAtMost", FILE, 361),
            ProgramFrame("bounding", FILE, 116)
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

        val failure = assertFailsWith<IllegalStateException> { outer(Unit) }

        val frames = listOf(
            ProgramFrame("inner", FILE, 133),
            ProgramFrame("outer", FILE, 137)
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

                total = total + number
            }

            Return(total)
        }

        val failure = assertFailsWith<IllegalStateException> { summing(3) }

        val frames = listOf(
            ProgramFrame("summing", FILE, 159),
            ProgramFrame("summing", FILE, 157)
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
            ProgramFrame("storing", FILE, 183),
            ProgramFrame("storing", FILE, 187)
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
            ProgramFrame("resuming", FILE, 206),
            ProgramFrame("resuming", FILE, 210)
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

        val failure = assertFailsWith<IllegalStateException> { producing(Unit) }

        val frames = listOf(
            ProgramFrame("producing", FILE, 228),
            ProgramFrame("producing", FILE, 232)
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

        val failure = assertFailsWith<IllegalStateException> { looping(Unit) }
        assertEquals(listOf(ProgramFrame("looping", FILE, 251)), failure.programFrames())
    }

    // A lambda a function runs is a frame of its own, called from the line running it.
    @Test
    fun runLambda() = trace { client ->
        val repeating by client.programs.creating {
            Twice {
                Throw(IllegalStateException(Literal("twice")))
            }
        }

        val failure = assertFailsWith<IllegalStateException> { repeating(Unit) }

        val frames = listOf(
            ProgramFrame("repeating", FILE, 265),
            ProgramFrame("Twice", FILE, 346),
            ProgramFrame("repeating", FILE, 264)
        )

        assertEquals(frames, failure.programFrames())
    }

    // A property writing statements is a frame of its own, named like a Kotlin getter.
    @Test
    fun property() = trace { client ->
        val reading by client.programs.creating {
            Echo(Refused.ToString())
        }

        val failure = assertFailsWith<IllegalStateException> { reading(Unit) }

        val frames = listOf(
            ProgramFrame("getRefused", FILE, 354),
            ProgramFrame("reading", FILE, 284)
        )

        assertEquals(frames, failure.programFrames())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun Throwable.programFrames(): List<ProgramFrame> =
        suppressedExceptions.filterIsInstance<ProgramStackTrace>().single().frames

    private fun trace(block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit) =
        trace(RoundTripClientEnvironment(), RoundTripServerEnvironment(), block)

    private fun traceLambdas(block: suspend (ShuttleClient<LambdaClientEnvironment>) -> Unit) =
        trace(LambdaClientEnvironment(), LambdaServerEnvironment { LambdaServerService() }, block)

    private fun <Services> trace(
        clientFactory: ClientEnvironmentFactory<Services>,
        serverFactory: ServerEnvironmentFactory<Connection>,
        block: suspend (ShuttleClient<Services>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = ShuttleServer.local(serverFactory, transport)
        val client = ShuttleClient(clientFactory, transport)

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
