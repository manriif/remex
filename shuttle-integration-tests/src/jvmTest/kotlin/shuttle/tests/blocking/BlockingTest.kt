package shuttle.tests.blocking

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.tests.blocking.dsl.Each
import shuttle.tests.blocking.dsl.Hold
import shuttle.tests.blocking.dsl.Keep
import shuttle.tests.blocking.dsl.Release
import shuttle.tests.blocking.dsl.RunKept
import shuttle.tests.blocking.dsl.ThreadName
import shuttle.tests.blocking.dsl.Weight
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BlockingTest {

    // While a blocking function waits off the program thread, the other tasks keep running.
    @Test
    fun tasksKeepRunning() = blocking { client, _ ->
        val held by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val _ = Launch { Release() }
            Return(Hold())
        }

        assertTrue(held(0).isBlocking)
    }

    // The lambdas a blocking function calls run back on the program thread.
    @Test
    fun lambdasOnProgramThread() = blocking { client, _ ->
        val threads by client.programs.creating(Int.adapter, String.adapter) { count ->
            var lambda by ""
            val function by Each(count) { _ -> lambda = ThreadName() }

            Return(function + Literal("|") + lambda)
        }

        val (function, lambda) = threads(2).split("|")

        assertTrue(function.isBlocking, function)
        assertFalse(lambda.isBlocking, lambda)
    }

    // A blocking call in a lambda a blocking function calls runs in place, the lambda never
    // suspends, like a row read inside forEachRow.
    @Test
    fun blockingInLambda() = blocking { client, _ ->
        val weighted by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0
            val _ = Each(count) { number -> total = total + Weight(number) }

            Return(total)
        }

        assertEquals((0 + 1 + 2) * 10, weighted(3))
    }

    // A kept lambda a later blocking call of its own program runs is handed back to the
    // program thread, like a lambda the blocking function takes.
    @Test
    fun keptLambdaInProgram() = blocking { client, _ ->
        val kept by client.programs.creating(Int.adapter, String.adapter) { offset ->
            var lambda by ""

            Keep { value ->
                lambda = ThreadName()
                value + offset
            }

            Return(RunKept(Literal(1)).ToString() + "|" + lambda)
        }

        val (result, lambda) = kept(2).split("|")

        assertEquals("3", result)
        assertFalse(lambda.isBlocking, lambda)
    }

    // Cancelling the program of an interruptible blocking call interrupts its thread, like
    // Kotlin's runInterruptible.
    @Test
    fun interruptible() = blocking { client, server ->
        coroutineScope {
            val call = launch { val _ = client.sleepUntilInterrupted() }

            assertTrue(withContext(Dispatchers.IO) { server.sleeping.await(5, SECONDS) })
            call.cancelAndJoin()
        }

        assertTrue(withContext(Dispatchers.IO) { server.interrupted.await(5, SECONDS) })
    }

    // A callback that is not suspend blocks the @Blocking function calling it until the client
    // answers.
    @Test
    fun blockingCallbacks() = blocking { client, _ ->
        assertEquals(2, client.scan(listOf("a", "bb", "c")) { it.length == 1 })
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun blocking(
        block: suspend (ShuttleClient<BlockingClientEnvironment>, BlockingServerService) -> Unit
    ) = runTest {
        val dispatcher = blockingDispatcher()
        val transport = TestTransport()
        val service = BlockingServerService()
        val server = ShuttleServer.local(
            factory = BlockingServerEnvironment { service },
            transport = transport,
            blockingDispatcher = dispatcher
        )

        val client = ShuttleClient(BlockingClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
            dispatcher.close()
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Blocking thread
///////////////////////////////////////////////////////////////////////////

// The dispatcher of blocking calls, whose single thread tells them apart.
internal fun blockingDispatcher() =
    Executors.newSingleThreadExecutor { Thread(it, BLOCKING_THREAD) }.asCoroutineDispatcher()

// In debug mode, coroutines append their name to the thread name.
internal val String.isBlocking: Boolean
    get() = startsWith(BLOCKING_THREAD)

private const val BLOCKING_THREAD = "blocking"
