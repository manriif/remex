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
package remex.tests.worker

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.server.RemexServer
import remex.tests.sealed.SealedClientEnvironment
import remex.tests.sealed.SealedServerEnvironment
import remex.tests.sealed.SqlValue
import remex.tests.sealed.describe
import remex.tests.sealed.eval
import remex.tests.sealed.rowOf
import remex.tests.sealed.series
import remex.tests.sealed.sum
import remex.tests.sealed.values
import remex.tests.stream.Branch
import remex.tests.stream.Chunk
import remex.tests.stream.StreamClientEnvironment
import remex.tests.stream.StreamServerEnvironment
import remex.tests.stream.chunkTotals
import remex.tests.stream.countTo
import remex.tests.stream.dsl.CountTo
import remex.tests.stream.weight
import remex.transport.worker.WorkerClientTransport
import remex.transport.worker.WorkerServerTransport
import kotlin.test.Test
import kotlin.test.assertEquals

// Remex between a page and its worker, through the public transports. A message channel stands
// for the worker in Node, so both sides run on one thread, like a page and a worker each do.
class WorkerTest {

    // Sealed values, in lists, recursive ones and flows, cross both ways.
    @Test
    fun sealedValues() = sealed { client ->
        assertEquals("integer 3", client.describe(SqlValue.Integer(3)))
        assertEquals(5, client.rowOf(5).values.size)
        assertEquals(3, client.values(3).toList().size)
        assertEquals(7.5, client.sum(flowOf(SqlValue.Integer(2), SqlValue.Real(5.5))))
        assertEquals(10, client.eval(client.series(4)))
    }

    // Collectors, nested and recursive flows, and a flow a program returns.
    @Test
    fun streams() = streams { client ->
        val taken = mutableListOf<Int>()
        client.countTo(3) { taken += it }

        assertEquals(listOf(0, 1, 2), taken)

        val chunks = flowOf(Chunk("a", flowOf(1, 2), null), Chunk("b", flowOf(3), flowOf(10)))
        assertEquals(listOf("a=3", "b=3+10"), client.chunkTotals(chunks))

        fun branch(value: Int, depth: Int): Branch = Branch(value, flow {
            if (depth > 0) {
                emit(branch(value + 1, depth - 1))
            }
        })

        assertEquals(1 + 2 + 3, client.weight(flowOf(branch(1, depth = 2))))

        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                CountTo(count, collector)
            }
        }

        assertEquals(listOf(0, 1, 2), counted(3).toList())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun sealed(block: suspend (RemexClient<SealedClientEnvironment>) -> Unit) =
        runTest {
            installWorker()

            val serverTransport = WorkerServerTransport()
            val server = RemexServer.local(SealedServerEnvironment(), serverTransport)
            val clientTransport = WorkerClientTransport("worker.js")
            val client = RemexClient(SealedClientEnvironment(), clientTransport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                clientTransport.close()
                serverTransport.close()
            }
        }

    private fun streams(block: suspend (RemexClient<StreamClientEnvironment>) -> Unit) =
        runTest {
            installWorker()

            val serverTransport = WorkerServerTransport()
            val server = RemexServer.local(StreamServerEnvironment(), serverTransport)
            val clientTransport = WorkerClientTransport("worker.js")
            val client = RemexClient(StreamClientEnvironment(), clientTransport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                clientTransport.close()
                serverTransport.close()
            }
        }
}

// The Worker of the page and the global scope of the worker are the two ports of a message
// channel. A port delivers what it receives once started, like a worker does.
private fun installWorker(): Unit = js(
    """(() => {
        const channel = new MessageChannel();
        const listen = (port, type, listener) => {
            port.addEventListener(type, listener);
            port.start();
        };

        globalThis.self = {
            postMessage: (message, transfer) => channel.port2.postMessage(message, transfer),
            addEventListener: (type, listener) => listen(channel.port2, type, listener),
            removeEventListener: (type, listener) => channel.port2.removeEventListener(type, listener)
        };

        globalThis.Worker = class {
            postMessage(message, transfer) { channel.port1.postMessage(message, transfer); }
            addEventListener(type, listener) { listen(channel.port1, type, listener); }
            removeEventListener(type, listener) { channel.port1.removeEventListener(type, listener); }
            terminate() { channel.port1.close(); channel.port2.close(); }
        };
    })()"""
)
