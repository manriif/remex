package shuttle.tests

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import shuttle.LimitExceededException
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.Repeat
import shuttle.server.ServerLimits
import shuttle.server.ShuttleServer
import shuttle.tests.stream.Batch
import shuttle.tests.stream.StreamClientEnvironment
import shuttle.tests.stream.StreamServerEnvironment
import shuttle.tests.stream.StreamServerService
import shuttle.tests.stream.dsl.Sum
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
                Repeat(count) { index -> collector.Emit(index) }
            }
        }

        assertEquals(10_000, ticks(10_000).toList().size)
    }

    @Test
    fun collectionSize() = limited(ServerLimits(collectionSize = 100)) { client ->
        val growing by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val numbers by MutableListOf(Int.adapter)

            Repeat(value) { index -> numbers.Add(index) }
            Return(numbers.Size)
        }

        assertEquals(100, growing(100))
        assertEquals("collectionSize", limit { growing(101) })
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
    fun flowBuffer() = runTest {
        val transport = TestTransport()
        val limits = ServerLimits(flowBuffer = 2_000)

        val server = ShuttleServer.remote(
            StreamServerEnvironment { StreamServerService() },
            transport,
            limits = { limits }
        )

        val client = ShuttleClient(StreamClientEnvironment(), transport)

        try {
            val buffered by client.programs.creating(Batch, Int.adapter) { batch ->
                Return(Sum(batch.values.Buffer(5_000)))
            }

            assertEquals("flowBuffer", limit { buffered(Batch(flowOf(1, 2))) })
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    // The name of the limit the block went over.
    private inline fun limit(block: () -> Any?): String =
        assertFailsWith<LimitExceededException> { val _ = block() }.limit

    private fun limited(
        limits: ServerLimits,
        block: suspend TestScope.(ShuttleClient<RoundTripClientEnvironment>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = ShuttleServer.remote(RoundTripServerEnvironment(), transport, { limits })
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
