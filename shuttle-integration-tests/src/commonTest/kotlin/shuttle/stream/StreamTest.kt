package shuttle.stream

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.dsl.reference.asReference
import shuttle.client.invocable.await
import shuttle.client.primitive.adapter
import shuttle.server.ShuttleServer
import shuttle.stream.dsl.CountTo
import shuttle.stream.dsl.ElementRejected
import shuttle.stream.dsl.Sum
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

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
    // It travels as the fault that fits, so the caller gets it back with its type.
    @Test
    fun failingFlow() = stream { client ->
        val broken = flow {
            emit(1)
            throw IllegalStateException("broken")
        }

        val failure = assertFailsWith<IllegalStateException> {
            client.sum(Numbers(broken)).await()
        }

        assertEquals("broken", failure.message)
    }

    // The matcher both sides share turns the client exception into a service fault.
    @Test
    fun serviceFaultFlow() = stream { client ->
        val failure = assertFailsWith<ElementRejectedException> {
            client.sum(Numbers(rejecting(4))).await()
        }

        assertEquals(4, failure.element)
    }

    // The server rebuilds the fault, so the function catches it like a Kotlin exception.
    @Test
    fun serverCatch() = stream { client ->
        assertEquals(-5, client.sumOrRejected(Numbers(rejecting(5))).await())
    }

    // The cause of a flow failure travels with it, down to the root cause.
    @Test
    fun failureCause() = stream { client ->
        val broken = flow<Int> {
            throw IllegalStateException("outer", ElementRejectedException(2))
        }

        val failure = assertFailsWith<IllegalStateException> {
            client.sum(Numbers(broken)).await()
        }

        assertEquals("outer", failure.message)
        assertEquals(2, assertIs<ElementRejectedException>(failure.cause).element)
    }

    // Coroutines may copy the failure the function rethrows across its own dispatcher change.
    // The copy still stands for the fault, so its cause still travels.
    @Test
    fun recoveredFailure() = stream { client ->
        val broken = flow<Int> {
            throw IllegalStateException("outer", ElementRejectedException(2))
        }

        val failure = assertFailsWith<IllegalStateException> {
            client.sumOnDefault(Numbers(broken)).await()
        }

        assertEquals("outer", failure.message)
        assertEquals(2, assertIs<ElementRejectedException>(failure.cause).element)
    }

    // A program catches the failure of its input flow by its fault.
    @Test
    fun caughtFlowFailure() = stream { client ->
        val read by client.programs.creating(Batch, Rejections) { batch ->
            var count by 0
            var last by 0

            Try<Unit> {
                For(batch.values) { _, _ -> count += Literal(1) }
            }.Catch(ElementRejected) { throwable ->
                val rejected by throwable
                last = rejected.data.element.asReference()
            }

            Rejections(count, last)
        }

        val result = read(Batch(rejecting(3))).await()

        assertEquals(2, result.count)
        assertEquals(3, result.last)
    }

    // A failing client collector fails the emit of the server function, then the call.
    @Test
    fun failingCollector() = stream { client ->
        val sink = FlowCollector<Int> { value ->
            if (value == 1) {
                throw ElementRejectedException(value)
            }
        }

        val failure = assertFailsWith<ElementRejectedException> {
            client.countTo(Counter(3, sink)).await()
        }

        assertEquals(1, failure.element)
    }

    // A program catches a failing emit and goes on, like a Kotlin emit that throws.
    @Test
    fun caughtCollectorFailure() = stream { client ->
        val received = mutableListOf<Int>()

        val sink = FlowCollector<Int> { value ->
            if (value == 2) {
                throw ElementRejectedException(value)
            }

            received += value
        }

        val emitted by client.programs.creating(Sink, Rejections) { input ->
            var count by 0
            var last by 0

            listOf(1, 2, 3).forEach { value ->
                Try<Unit> {
                    input.sink.Emit(Literal(value))
                }.Catch(ElementRejected) { throwable ->
                    val rejected by throwable
                    count += Literal(1)
                    last = rejected.data.element.asReference()
                }
            }

            Rejections(count, last)
        }

        val result = emitted(Sink(sink)).await()

        assertEquals(listOf(1, 3), received)
        assertEquals(1, result.count)
        assertEquals(2, result.last)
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

    // Emits up to the element it rejects.
    private fun rejecting(element: Int) = flow {
        (1 until element).forEach { emit(it) }
        throw ElementRejectedException(element)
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
