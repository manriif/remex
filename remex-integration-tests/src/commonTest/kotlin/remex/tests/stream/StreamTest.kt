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
package remex.tests.stream

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.stdlib.dsl.IllegalStateException
import remex.client.stream.buffered
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.stream.dsl.Batches
import remex.tests.stream.dsl.CountTo
import remex.tests.stream.dsl.ElementRejected
import remex.tests.stream.dsl.Gaps
import remex.tests.stream.dsl.Sum
import remex.tests.stream.dsl.SumFirstTwo
import remex.tests.stream.dsl.Ticks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class StreamTest {

    private val service = StreamServerService()

    // The function collects the client flow.
    @Test
    fun flowArgument() = stream { client ->
        assertEquals(6, client.sum(flowOf(1, 2, 3)))
    }

    // Stopping early closes the client flow, which never ends on its own. Like a Kotlin flow
    // through flowOn, it runs ahead of the server up to its buffer: the window of the connection,
    // then the one waiting for room. How far it got depends on when the stop reaches it.
    @Test
    fun earlyStop() = stream { client ->
        val endless = Endless()

        assertEquals(3, client.sumFirstTwo(endless.flow))
        assertTrue(endless.computed in 2..flowWindow + 1, "${endless.computed} computed")
    }

    // A program buffers a client flow like Kotlin's buffer. A rendezvous hands each element over
    // when the server asks for it, its producer computing the next one meanwhile.
    @Test
    fun bufferedFlow() = stream { client ->
        val rendezvous by client.programs.creating(Batch, Int.adapter) { batch ->
            SumFirstTwo(batch.Values.Buffer(Channel.RENDEZVOUS))
        }

        val small by client.programs.creating(Batch, Int.adapter) { batch ->
            SumFirstTwo(batch.Values.Buffer(8))
        }

        val first = Endless()
        val second = Endless()

        assertEquals(3, rendezvous(Batch(first.flow)))
        assertEquals(3, small(Batch(second.flow)))
        assertEquals(3, first.computed)
        assertEquals(9, second.computed)
    }

    // A flow longer than its buffer crosses in batches, the receiver asking for more as it takes
    // elements, each way.
    @Test
    fun longFlows() = stream { client ->
        val count = 1000
        val indices = (0 until count).toList()

        val returned by client.programs.creating(Int.adapter, Int.adapter.flow) { size ->
            Ticks(size).Map(Int.adapter) { it.Index }
        }

        assertEquals(indices.sum(), client.sum(indices.asFlow()))
        assertEquals(indices, client.ticks(count).toList().map { it.index })
        assertEquals(indices, returned(count).toList())
    }

    // A program buffers the flow it returns, as a rendezvous or without limit too.
    @Test
    fun bufferedReturnedFlow() = stream { client ->
        val rendezvous by client.programs.creating(Int.adapter, Int.adapter.flow) { size ->
            Ticks(size).Map(Int.adapter) { it.Index }.Buffer(Channel.RENDEZVOUS)
        }

        val unlimited by client.programs.creating(Int.adapter, Int.adapter.flow) { size ->
            Ticks(size).Map(Int.adapter) { it.Index }.Buffer(Channel.UNLIMITED)
        }

        assertEquals((0 until 100).toList(), rendezvous(100).toList())
        assertEquals((0 until 100).toList(), unlimited(100).toList())
    }

    // A flow produced and read on the server runs ahead of its collection when buffered.
    @Test
    fun bufferedServerFlow() = stream { client ->
        val total by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            Sum(counted.Buffer(2))
        }

        assertEquals((0 until 10).sum(), total(10))
    }

    // The function emits into the client collector, each element waiting until it is taken.
    @Test
    fun collectorArgument() = stream { client ->
        val received = mutableListOf<Int>()
        val sink = FlowCollector<Int> { received += it }

        client.countTo(3, sink)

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
            client.sum(broken)
        }

        assertEquals("broken", failure.message)
    }

    // The matcher both sides share turns the client exception into a service fault.
    @Test
    fun serviceFaultFlow() = stream { client ->
        val failure = assertFailsWith<ElementRejectedException> {
            client.sum(rejecting(4))
        }

        assertEquals(4, failure.element)
    }

    // The server rebuilds the fault, so the function catches it like a Kotlin exception.
    @Test
    fun serverCatch() = stream { client ->
        assertEquals(-5, client.sumOrRejected(rejecting(5)))
    }

    // The cause of a flow failure travels with it, down to the root cause.
    @Test
    fun failureCause() = stream { client ->
        val broken = flow<Int> {
            throw IllegalStateException("outer", ElementRejectedException(2))
        }

        val failure = assertFailsWith<IllegalStateException> {
            client.sum(broken)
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
            client.sumOnDefault(broken)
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

            Try {
                For(batch.Values) { _, _ ->
                    count += Literal(1)
                }
            }.Catch(ElementRejected) { throwable ->
                val rejected by throwable
                last = rejected.Data.Element
            }

            Rejections(count, last)
        }

        val result = read(Batch(rejecting(3)))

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
            client.countTo(3, sink)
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
                Try {
                    input.Sink.Emit(Literal(value))
                }.Catch(ElementRejected) { throwable ->
                    val rejected by throwable
                    count += Literal(1)
                    last = rejected.Data.Element
                }
            }

            Rejections(count, last)
        }

        val result = emitted(Sink(sink))

        assertEquals(listOf(1, 3), received)
        assertEquals(1, result.count)
        assertEquals(2, result.last)
    }

    // The server runs ahead of a buffered collector: the function emitted everything before the
    // collector took its first element, which waits for that. The collector still takes every
    // element in order before the call returns. A collector that is not buffered would wait
    // forever here, since the function waits for it.
    @Test
    fun bufferedCollector() = stream { client ->
        val received = mutableListOf<Int>()

        val sink = FlowCollector<Int> { value ->
            service.counted.await()
            received += value
        }

        client.countTo(3, sink.buffered())

        assertEquals(listOf(0, 1, 2), received)
    }

    // A program emits into a buffered collector of its input like into any other.
    @Test
    fun bufferedProgramCollector() = stream { client ->
        val received = mutableListOf<Int>()

        val emitted by client.programs.creating(Sink, Int.adapter) { input ->
            listOf(1, 2, 3).forEach { input.Sink.Emit(Literal(it)) }
            Literal(3)
        }

        assertEquals(3, emitted(Sink(FlowCollector<Int> { received += it }.buffered(2))))
        assertEquals(listOf(1, 2, 3), received)
    }

    // A buffered collector that fails ends the call with its own exception: the emit of its
    // element returned already, so the function cannot get it.
    @Test
    fun failingBufferedCollector() = stream { client ->
        val rejected = ElementRejectedException(1)

        val sink = FlowCollector<Int> { value ->
            if (value == 1) {
                throw rejected
            }
        }

        val failure = assertFailsWith<ElementRejectedException> {
            client.countTo(3, sink.buffered())
        }

        assertSame(rejected, failure)
    }

    // A buffer without capacity is no buffer: each emit waits for its element, and fails with it.
    @Test
    fun rendezvousCollector() = stream { client ->
        val sink = FlowCollector<Int> { value ->
            if (value == 1) {
                throw ElementRejectedException(value)
            }
        }

        val failure = assertFailsWith<ElementRejectedException> {
            client.countTo(3, sink.buffered(Channel.RENDEZVOUS))
        }

        assertEquals(1, failure.element)
        assertFailsWith<IllegalArgumentException> { sink.buffered(Channel.CONFLATED) }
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

            Return(Totals(Sum(batch.Values), Sum(produced), Sum(counted)))
        }

        val result = totals(Batch(flowOf(1, 2, 3)))

        assertEquals(6, result.input)
        assertEquals(30, result.produced)
        assertEquals(6, result.counted)
    }

    // Like a Kotlin flow, a producer fails its collection, where the program catches the failure.
    @Test
    fun caughtProducerFailure() = stream { client ->
        val read by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val produced by Produce(Int.adapter) { collector ->
                collector.Emit(value)
                Throw(IllegalStateException(Literal("broken")))
            }

            var total by 0

            Try {
                For(produced) { _, element ->
                    total += element
                }
            }.Catch(IllegalStateException) { _ ->
                total += Literal(100)
            }

            total
        }

        assertEquals(105, read(5))
    }

    // A collection that stops early stops its producer at its emit, so its finally blocks run,
    // like the emit of a Kotlin flow whose collection stopped.
    @Test
    fun stoppedProducer() = stream { client ->
        val read by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var cleaned by 0

            val produced by Produce(Int.adapter) { collector ->
                Try {
                    collector.Emit(value)
                    collector.Emit(value)
                }.Finally {
                    cleaned = Literal(1)
                }
            }

            For(produced) { loop, _ ->
                loop.Break()
            }

            cleaned
        }

        assertEquals(1, read(5))
    }

    // A flow function emits models, nullable values and collections.
    @Test
    fun elementFlows() = stream { client ->
        val ticks = client.ticks(3).toList().map { it.index to it.label }

        assertEquals(listOf(0 to "even", 1 to null, 2 to "even"), ticks)
        assertEquals(listOf(0, null, 2), client.gaps(3).toList())
        assertEquals(listOf(emptyList(), listOf(0), listOf(0, 1)), client.batches(3).toList())
    }

    // A function reads the flows of the elements of its input flow, nullable ones included.
    @Test
    fun nestedFlows() = stream { client ->
        val chunks = flowOf(Chunk("a", flowOf(1, 2), null), Chunk("b", flowOf(3), flowOf(10)))

        assertEquals(listOf("a=3", "b=3+10"), client.chunkTotals(chunks))
    }

    // The client keeps the elements whose flows the server may still read, however far ahead
    // their flow ran.
    @Test
    fun longNestedFlows() = stream { client ->
        val chunks = (1..200).asFlow().map { Chunk("$it", flowOf(it), null) }

        assertEquals((1..200).map { "$it=$it" }, client.chunkTotals(chunks))
    }

    // The elements of a flow hold flows of their own model, as deep as they go.
    @Test
    fun recursiveFlows() = stream { client ->
        fun branch(value: Int, depth: Int): Branch = Branch(value, flow {
            if (depth > 0) {
                emit(branch(value + 1, depth - 1))
                emit(branch(value + 1, depth - 1))
            }
        })

        assertEquals(1 + 2 * 2 + 4 * 3 + 8 * 4, client.weight(flowOf(branch(1, depth = 3))))
    }

    // A flow of an element is read while its element is the current one, like the client keeps it.
    @Test
    fun lateNestedFlow() = stream { client ->
        val chunks = flowOf(Chunk("a", flowOf(1, 2), null), Chunk("b", flowOf(3), null))

        val failure = assertFailsWith<IllegalStateException> {
            client.lateTotal(chunks)
        }

        val message = "A nested flow is read only while its element is the current one"
        assertEquals(message, failure.message)
    }

    // Programs read the elements of those flows like function outputs.
    @Test
    fun elementFlowPrograms() = stream { client ->
        val scaled by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Ticks(count).Map(Int.adapter) { it.Index * Literal(10) }
        }

        val counted by client.programs.creating(Int.adapter, Int.adapter) { count ->
            Gaps(count).Count() + Batches(count).Count()
        }

        assertEquals(listOf(0, 10, 20), scaled(3).toList())
        assertEquals(6, counted(3))
    }

    // Counts the elements it computed.
    private class Endless {

        var computed = 0

        val flow = flow {
            while (true) {
                emit(++computed)
            }
        }
    }

    // Emits up to the element it rejects.
    private fun rejecting(element: Int) = flow {
        (1 until element).forEach { emit(it) }
        throw ElementRejectedException(element)
    }

    private fun stream(
        block: suspend TestTransport.(RemexClient<StreamClientEnvironment>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(StreamServerEnvironment { service }, transport)
        val client = RemexClient(StreamClientEnvironment(), transport)

        try {
            transport.block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
