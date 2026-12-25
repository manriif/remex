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

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.stdlib.dsl.AsFlow
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.stream.dsl.CountTo
import remex.tests.stream.dsl.Sum
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReturnedFlowTest {

    // A produced flow is cold inside a program too: each collection runs its producer again.
    @Test
    fun coldProduce() = stream { client ->
        val totals by client.programs.creating(Batch, Totals) { batch ->
            val produced by Produce(Int.adapter) { collector ->
                collector.Emit(Literal(10))
                collector.Emit(Literal(20))
            }

            Return(Totals(Sum(batch.Values), Sum(produced), Sum(produced)))
        }

        val result = totals(Batch(flowOf(1)))

        assertEquals(30, result.produced)
        assertEquals(30, result.counted)
    }

    // A returned flow runs again at each collection, with the input it captured.
    @Test
    fun recollected() = stream { client ->
        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }
        }

        val flow = counted(3)

        assertEquals(listOf(0, 1, 2), flow.toList())
        assertEquals(listOf(0, 1, 2), flow.toList())
    }

    // A derived flow captures the flow it reads as a closure too, and the locals it reads.
    @Test
    fun derived() = stream { client ->
        val shifted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            val offset by count * Literal(10)

            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            counted.Map(Int.adapter) { it + offset }.Filter { it GreaterThan offset }
        }

        assertEquals(listOf(31, 32), shifted(3).toList())
    }

    // The flows of a collection share the variables they captured, like in the program.
    // Each collection starts from the values captured when the program returned.
    @Test
    fun sharedVariable() = stream { client ->
        val tracked by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            var seen by 0

            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            val counting by counted.OnEach { seen += Literal(1) }

            Produce(Int.adapter) { collector ->
                For(counting) { _, _ -> }
                collector.Emit(seen)
            }
        }

        val flow = tracked(3)

        assertEquals(listOf(3), flow.toList())
        assertEquals(listOf(3), flow.toList())
    }

    // Stopping early cancels the producer on the server.
    @Test
    fun earlyStop() = stream { client ->
        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }
        }

        assertEquals(0, counted(1_000_000).first())
    }

    // An output model holds flows, each one a closure of its own.
    @Test
    fun modelFlows() = stream { client ->
        val counts by client.programs.creating(Int.adapter, Counts) { count ->
            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            val steps by Produce(Step) { collector ->
                collector.Emit(Step(count, Literal("step")))
            }

            Counts(count, counted, counted.Map(Int.adapter) { it + count }, steps)
        }

        val result = counts(2)

        assertEquals(2, result.count)
        assertEquals(listOf(0, 1), result.counted.toList())
        assertEquals(listOf(2, 3), result.shifted?.toList())
        assertEquals(listOf(2 to "step"), result.steps.toList().map { it.index to it.label })
    }

    // The models of a list hold flows too.
    @Test
    fun listedFlows() = stream { client ->
        val rounds by client.programs.creating(Int.adapter, Rounds) { count ->
            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            val steps by Produce(Step) { collector ->
                collector.Emit(Step(count, Literal("step")))
            }

            val first by Counts(count, counted, counted, steps)
            val second by Counts(count + Literal(1), counted.Take(Literal(1)), counted, steps)

            Rounds(ListOf(first, second))
        }

        val result = rounds(2).rounds

        assertEquals(listOf(2, 3), result.map { it.count })
        assertEquals(listOf(listOf(0, 1), listOf(0)), result.map { it.counted.toList() })
    }

    // The operators of Kotlin flows, run on the server.
    @Test
    fun operators() = stream { client ->
        val shaped by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            counted.Drop(Literal(1))
                .DropWhile { it LessThan Literal(3) }
                .TakeWhile { it LessThan Literal(8) }
                .FilterNot { it Equals Literal(5) }
        }

        val firsts by client.programs.creating(Int.adapter, Int.adapter) { count ->
            var seen by 0

            val counted by Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }

            val first by counted.OnEach { seen += Literal(1) }.First()
            val none by counted.Drop(count).FirstOrNull() OrElse Literal(100)

            first + none + seen
        }

        assertEquals(listOf(3, 4, 6, 7), shaped(10).toList())
        assertEquals(101, firsts(10))
    }

    // Like Kotlin, Drop and Take check their count as soon as they are called.
    @Test
    fun operatorCounts() = stream { client ->
        val dropped by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { CountTo(Literal(3), it) }.Drop(count)
        }

        val taken by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { CountTo(Literal(3), it) }.Take(count)
        }

        val drop = assertFailsWith<IllegalArgumentException> { dropped(-1) }
        val take = assertFailsWith<IllegalArgumentException> { taken(0) }

        assertEquals("Drop count should be non-negative, but had -1", drop.message)
        assertEquals("Requested element count 0 should be positive", take.message)
        assertEquals(listOf(0, 1, 2), dropped(0).toList())
    }

    // A collection read as a flow comes whole.
    @Test
    fun collection() = stream { client ->
        val listed by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            ListOf(count, count + Literal(1)).AsFlow()
        }

        assertEquals(listOf(4, 5), listed(4).toList())
    }

    // A returned flow reads the flows of the input again at each collection.
    @Test
    fun inputFlow() = stream { client ->
        val mapped by client.programs.creating(Batch, Int.adapter.flow) { batch ->
            batch.Values.Map(Int.adapter) { it + Literal(1) }
        }

        val flow = mapped(Batch(flowOf(1, 2)))

        assertEquals(listOf(2, 3), flow.toList())
        assertEquals(listOf(2, 3), flow.toList())
    }

    // A returned flow emits to the collectors of the input too.
    @Test
    fun inputCollector() = stream { client ->
        val received = mutableListOf<Int>()

        val echoed by client.programs.creating(Sink, Int.adapter.flow) { input ->
            Produce(Int.adapter) { collector ->
                input.Sink.Emit(Literal(1))
                collector.Emit(Literal(2))
            }
        }

        assertEquals(listOf(2), echoed(Sink(FlowCollector(received::add))).toList())
        assertEquals(listOf(1), received)
    }

    private fun stream(block: suspend (RemexClient<StreamClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()

            val server = RemexServer.local(
                StreamServerEnvironment { StreamServerService() },
                transport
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
