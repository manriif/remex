package shuttle.stream

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.primitive.adapter
import shuttle.server.ShuttleServer
import shuttle.stream.dsl.CountTo
import shuttle.stream.dsl.Sum
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class StreamTest {

    // The function collects the client flow.
    @Test
    fun flowArgument() = stream { client ->
        assertEquals(6, client.sum(Numbers(flowOf(1, 2, 3))).await())
    }

    // Stopping early closes the client flow, which never ends on its own.
    @Test
    fun earlyStop() = stream { client ->
        val endless = flow {
            var value = 1

            while (true) {
                emit(value++)
            }
        }

        assertEquals(3, client.sumFirstTwo(Numbers(endless)).await())
    }

    // The function emits into the client collector, each element waiting until it is taken.
    @Test
    fun collectorArgument() = stream { client ->
        val received = mutableListOf<Int>()
        val sink = FlowCollector<Int> { received += it }

        client.countTo(Counter(3, sink)).await()

        assertEquals(listOf(0, 1, 2), received)
    }

    // A failing client flow fails the collection inside the function, then the call.
    @Test
    fun failingFlow() = stream { client ->
        val broken = flow {
            emit(1)
            throw IllegalStateException("broken")
        }

        val failure = assertFailsWith<IllegalStateException> {
            client.sum(Numbers(broken)).await()
        }

        assertTrue("broken" in failure.message.orEmpty(), failure.message)
    }

    // A program passes its input flow, a produced flow and a produced collector to functions.
    @Test
    fun programStreams() = stream { client ->
        val totals by client.programs.creating(Batch, Totals) { batch ->
            val produced by Produce(Int.adapter) { collector ->
                collector.Emit(Literal(10))
                collector.Emit(Literal(20))
            }

            val counted by Produce(Int.adapter) { collector ->
                CountTo(Literal(4), collector)
            }

            Return(Totals(Sum(batch.values), Sum(produced), Sum(counted)))
        }

        val result = totals(Batch(flowOf(1, 2, 3))).await()

        assertEquals(6, result.input)
        assertEquals(30, result.produced)
        assertEquals(6, result.counted)
    }

    private fun stream(block: suspend (ShuttleClient<StreamClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(StreamServerEnvironment(StreamServerService()), transport)
            val client = ShuttleClient(StreamClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
