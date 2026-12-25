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
package remex.tests

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import remex.LimitExceededException
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.stdlib.dsl.Contains
import remex.client.stdlib.dsl.Repeat
import remex.client.stdlib.dsl.Split
import remex.client.stdlib.dsl.Sum
import remex.server.RemexServer
import remex.server.ServerLimits
import remex.tests.stream.Batch
import remex.tests.stream.StreamClientEnvironment
import remex.tests.stream.StreamServerEnvironment
import remex.tests.stream.StreamServerService
import remex.tests.stream.dsl.Sum
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

// What a remote server lets a session use. An invocation over a limit fails with an exception
// naming it, and the session goes on.
class LimitsTest {

    // A loop that never sends anything stops at the instruction budget of its invocation.
    @Test
    fun instructions() = limited(ServerLimits(instructions = 10_000)) { client ->
        val looping by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var sum by 0

            Repeat(value) { sum += Literal(1) }
            Return(sum)
        }

        assertEquals(100, looping(100))
        assertEquals("instructions", limit { looping(1_000_000) })
        assertEquals(10, looping(10))
    }

    // Each element a flow sends to the client gives the instructions back, so a subscription goes
    // on for as long as it sends.
    @Test
    fun subscription() = limited(ServerLimits(instructions = 1_000)) { client ->
        val ticks by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                Repeat(count) { collector.Emit(it) }
            }
        }

        assertEquals(10_000, ticks(10_000).toList().size)
    }

    @Test
    fun collectionSize() = limited(ServerLimits(collectionSize = 100)) { client ->
        val growing by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val numbers by MutableListOf(Int.adapter)

            Repeat(value) { numbers.Add(it) }
            Return(numbers.Size)
        }

        assertEquals(100, growing(100))
        assertEquals("collectionSize", limit { growing(101) })

        // A text that may hold more parts than a list is cut part by part, checked as they come.
        val parts by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Literal("a,").Repeat(value).Split(",").Size)
        }

        assertEquals(50, parts(49))
        assertEquals("collectionSize", limit { parts(100) })
    }

    // A program holds its values within its memory, while those it dropped no longer count.
    @Test
    fun memory() = limited(ServerLimits(memory = 1_000_000)) { client ->
        val hoarding by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val lists by MutableListOf(ListOf(Literal(0)))

            Repeat(count) {
                val list by MutableListOf(Int.adapter)
                Repeat(Literal(1_000)) { list.Add(it) }
                lists.Add(list)
            }

            Return(lists.Size)
        }

        val churning by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var total by 0

            Repeat(count) {
                val list by MutableListOf(Int.adapter)
                Repeat(Literal(1_000)) { list.Add(it) }
                total += list.Size
            }

            Return(total)
        }

        assertEquals(11, hoarding(10))
        assertEquals("memory", limit { hoarding(100) })
        assertEquals(100_000, churning(100))
    }

    // What a task returned stays with its deferred, awaited or not, and counts as memory there.
    @Test
    fun deferredResults() = limited(ServerLimits(memory = 1_000_000)) { client ->
        val hoarding by client.programs.creating(Int.adapter, Int.adapter) { size ->
            // A Kotlin loop writes the tasks, which the program keeps without awaiting them.
            val tasks = List(100) {
                Async {
                    val list by MutableListOf(Int.adapter)

                    Repeat(size) { list.Add(it) }
                    list
                }
            }

            tasks.forEach { it.Join() }
            Return(Literal(tasks.size))
        }

        assertEquals(100, hoarding(10))
        assertEquals("memory", limit { hoarding(1_000) })
    }

    // A step through many elements spends an instruction per element.
    @Test
    fun steps() = limited(ServerLimits(instructions = 100_000)) { client ->
        val summing by client.programs.creating(Int.adapter, Int.adapter) { rounds ->
            val list by MutableListOf(Int.adapter)
            var total by 0

            Repeat(Literal(1_000)) { list.Add(it) }
            Repeat(rounds) { total += list.Sum() }
            Return(total)
        }

        assertEquals(10 * 499_500, summing(10))
        assertEquals("instructions", limit { summing(1_000) })
    }

    // A search compares up to the length of the text times that of the pattern, so a long one
    // spends as it goes.
    @Test
    fun search() = limited(ServerLimits(instructions = 1_000_000)) { client ->
        val searching by client.programs.creating(Int.adapter, Boolean.adapter) { length ->
            val text by Literal("a").Repeat(length)
            val pattern by Literal("a").Repeat(length / Literal(2)) + Literal("b")

            Return(text.Contains(pattern))
        }

        assertEquals(false, searching(1_000))
        assertEquals("instructions", limit { searching(100_000) })
    }

    @Test
    fun stringLength() = limited(ServerLimits(stringLength = 1_000)) { client ->
        val repeated by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Literal("ab").Repeat(value).Length)
        }

        val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var text by Literal("ab")

            Repeat(value) { text += text }
            Return(text.Length)
        }

        assertEquals(1_000, repeated(500))
        assertEquals("stringLength", limit { repeated(501) })
        assertEquals(512, doubled(8))
        assertEquals("stringLength", limit { doubled(9) })
    }

    // A task inside more tasks than allowed fails before it runs.
    @Test
    fun depth() = limited(ServerLimits(depth = 1)) { client ->
        val nested by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val outer by Async {
                val inner by Async { value }
                inner.Await()
            }

            Return(outer.Await())
        }

        assertEquals("depth", limit { nested(1) })
    }

    @Test
    fun invocations() = limited(ServerLimits(invocations = 1)) { client ->
        val waiting by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Delay(Literal(1_000L))
            Return(value)
        }

        val first = async { waiting(1) }

        withContext(Dispatchers.Default) { delay(200.milliseconds) }

        assertEquals("invocations", limit { waiting(2) })
        assertEquals(1, first.await())
    }

    @Test
    fun timeout() = limited(ServerLimits(timeout = 100.milliseconds)) { client ->
        val sleeping by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Delay(Literal(5_000L))
            Return(value)
        }

        assertEquals("timeout", limit { sleeping(1) })
    }

    // A flow buffering more than allowed fails, the buffer of its window included.
    @Test
    fun flowBuffer() = streamed(ServerLimits(flowBuffer = 2_000)) { client ->
        val buffered by client.programs.creating(Batch, Int.adapter) { batch ->
            Return(Sum(batch.Values.Buffer(5_000)))
        }

        assertEquals("flowBuffer", limit { buffered(Batch(flowOf(1, 2))) })
    }

    // A flow that never ends fails at the size of the list it fills.
    @Test
    fun endlessFlow() = streamed(ServerLimits(collectionSize = 100)) { client ->
        val listed by client.programs.creating(Batch, Int.adapter) { batch ->
            Return(batch.Values.ToList().Size)
        }

        val endless = flow {
            while (true) {
                emit(1)
            }
        }

        assertEquals("collectionSize", limit { listed(Batch(endless)) })
    }

    // The elements a client flow sends ahead count against the memory of the invocation, so a
    // program that reads slowly fails before the client fills the server.
    @Test
    fun bufferedFlow() = streamed(ServerLimits(memory = 50_000)) { client ->
        val slow by client.programs.creating(Batch, Int.adapter) { batch ->
            var count by 0

            For(batch.Values.Buffer(4_000)) { _, _ ->
                If(count Equals Literal(0)) {
                    Delay(Literal(500L))
                }

                count += Literal(1)
            }

            Return(count)
        }

        val values = flow {
            repeat(4_000) { emit(it) }
        }

        assertEquals("memory", limit { slow(Batch(values)) })
    }

    // The name of the limit the block went over.
    private inline fun limit(block: () -> Any?): String =
        assertFailsWith<LimitExceededException> { val _ = block() }.limit

    private fun limited(
        limits: ServerLimits,
        block: suspend TestScope.(RemexClient<RoundTripClientEnvironment>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.remote(RoundTripServerEnvironment(), transport, { limits })
        val client = RemexClient(RoundTripClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    private fun streamed(
        limits: ServerLimits,
        block: suspend TestScope.(RemexClient<StreamClientEnvironment>) -> Unit
    ) = runTest {
        val transport = TestTransport()

        val server = RemexServer.remote(
            StreamServerEnvironment { StreamServerService() },
            transport,
            limits = { limits }
        )

        val client = RemexClient(StreamClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
