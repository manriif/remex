package shuttle.blocking

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import shuttle.blocking.dsl.Each
import shuttle.blocking.dsl.Hold
import shuttle.blocking.dsl.Keep
import shuttle.blocking.dsl.Release
import shuttle.blocking.dsl.RunKept
import shuttle.blocking.dsl.ThreadName
import shuttle.blocking.dsl.Weight
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BlockingTest {

    // While a blocking function waits off the program thread, the other tasks keep running.
    @Test
    fun tasksKeepRunning() = blocking { client ->
        val held by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val _ = Launch { Release() }
            Return(Hold())
        }

        assertTrue(held(0).isBlocking)
    }

    // The lambdas a blocking function calls run back on the program thread.
    @Test
    fun lambdasOnProgramThread() = blocking { client ->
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
    fun blockingInLambda() = blocking { client ->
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
    fun keptLambdaInProgram() = blocking { client ->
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

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun blocking(block: suspend (ShuttleClient<BlockingClientEnvironment>) -> Unit) =
        runTest {
            val executor = Executors.newSingleThreadExecutor { Thread(it, BLOCKING_THREAD) }
            val dispatcher = executor.asCoroutineDispatcher()
            val transport = MemoryTransport()
            val environment = BlockingServerEnvironment(BlockingServerService())

            val server = ShuttleServer(environment, transport, blockingDispatcher = dispatcher)
            val client = ShuttleClient(BlockingClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
                dispatcher.close()
            }
        }

    // In debug mode, coroutines append their name to the thread name.
    private val String.isBlocking: Boolean
        get() = startsWith(BLOCKING_THREAD)

    private companion object {

        const val BLOCKING_THREAD = "blocking"
    }
}
