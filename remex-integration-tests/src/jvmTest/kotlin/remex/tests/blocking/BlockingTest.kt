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
package remex.tests.blocking

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Repeat
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.blocking.dsl.Each
import remex.tests.blocking.dsl.Hold
import remex.tests.blocking.dsl.Keep
import remex.tests.blocking.dsl.Locked
import remex.tests.blocking.dsl.Owned
import remex.tests.blocking.dsl.Release
import remex.tests.blocking.dsl.RunKept
import remex.tests.blocking.dsl.Steady
import remex.tests.blocking.dsl.ThreadName
import remex.tests.blocking.dsl.Tick
import remex.tests.blocking.dsl.Weight
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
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

    // The lambdas a blocking function calls run on its thread, like Kotlin lambdas.
    @Test
    fun lambdasOnCallingThread() = blocking { client, _ ->
        val threads by client.programs.creating(Int.adapter, String.adapter) { count ->
            var lambda by ""
            val function by Each(count) { _ -> lambda = ThreadName() }

            Return(function + Literal("|") + lambda)
        }

        val [function, lambda] = threads(2).split("|")

        assertTrue(function.isBlocking, function)
        assertTrue(lambda.isBlocking, lambda)
    }

    // A lock that the thread of a blocking function owns is still held in the lambdas it calls,
    // and in the blocking calls of their body, like the mutex of a database connection.
    @Test
    fun lambdaKeepsThreadLock() = blocking { client, _ ->
        val owned by client.programs.creating(Int.adapter, Boolean.adapter) { _ ->
            var owned by false
            Locked { owned = Owned() }

            Return(owned)
        }

        assertTrue(owned(0))
    }

    // While a lambda of a blocking function runs, its program runs nothing else: a task that
    // ticks beside the call never ticks during the lambda.
    @Test
    fun lambdaHoldsProgram() = blocking { client, _ ->
        val steady by client.programs.creating(Int.adapter, Boolean.adapter) { count ->
            var steady by true

            val _ = Launch {
                Repeat(Literal(200)) {
                    Tick()
                    Delay(Literal(1L))
                }
            }

            val _ = Each(count) { _ -> steady = steady And Steady() }

            Return(steady)
        }

        assertTrue(steady(5))
    }

    // A blocking call in a lambda a blocking function calls runs in place, the lambda never
    // suspends, like a row read inside forEachRow.
    @Test
    fun blockingInLambda() = blocking { client, _ ->
        val weighted by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0
            val _ = Each(count) { total += Weight(it) }

            Return(total)
        }

        assertEquals((0 + 1 + 2) * 10, weighted(3))
    }

    // A kept lambda that a later blocking call of its own program runs is called on the thread of
    // that call, like a lambda the blocking function takes.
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

        val [result, lambda] = kept(2).split("|")

        assertEquals("3", result)
        assertTrue(lambda.isBlocking, lambda)
    }

    // Once its program ended, a kept lambda still runs on the thread that calls it, so the lock
    // that this thread owns is held in its body.
    @Test
    fun keptLambdaAfterProgram() = blocking { client, _ ->
        val keep by client.programs.creating(Int.adapter, Int.adapter) { offset ->
            Keep { value ->
                val result by If(Owned()) { value + offset }.Else { Literal(-1) }
                result
            }

            Return(offset)
        }

        assertEquals(2, keep(2))
        assertEquals(3, client.runKept(1))
    }

    // Once its program ended, the body of a kept lambda that a blocking function calls passes a
    // lambda of its own to another blocking function, which calls it on the same thread.
    @Test
    fun keptLambdaPassesLambda() = blocking { client, _ ->
        val keep by client.programs.creating(Int.adapter, Int.adapter) { offset ->
            Keep { value ->
                var owned by 0
                val _ = Each(value) { If(Owned()) { owned += Literal(1) } }

                owned + offset
            }

            Return(offset)
        }

        assertEquals(2, keep(2))
        assertEquals(3 + 2, client.runKept(3))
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
        block: suspend (RemexClient<BlockingClientEnvironment>, BlockingServerService) -> Unit
    ) = runTest {
        val dispatcher = blockingDispatcher()
        val transport = TestTransport()
        val service = BlockingServerService()
        val server = RemexServer.local(
            environment = BlockingServerEnvironment { service },
            transport = transport,
            blockingDispatcher = dispatcher
        )

        val client = RemexClient(BlockingClientEnvironment(), transport)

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
