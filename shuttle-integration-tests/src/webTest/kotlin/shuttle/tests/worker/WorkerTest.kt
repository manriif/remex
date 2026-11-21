@file:OptIn(ExperimentalWasmJsInterop::class)

package shuttle.tests.worker

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.adapter.flow
import shuttle.server.ShuttleServer
import shuttle.tests.sealed.Expr
import shuttle.tests.sealed.SealedClientEnvironment
import shuttle.tests.sealed.SealedServerEnvironment
import shuttle.tests.sealed.SqlValue
import shuttle.tests.sealed.describe
import shuttle.tests.sealed.eval
import shuttle.tests.sealed.rowOf
import shuttle.tests.sealed.series
import shuttle.tests.sealed.sum
import shuttle.tests.sealed.values
import shuttle.tests.stream.Branch
import shuttle.tests.stream.Chunk
import shuttle.tests.stream.StreamClientEnvironment
import shuttle.tests.stream.StreamServerEnvironment
import shuttle.tests.stream.chunkTotals
import shuttle.tests.stream.countTo
import shuttle.tests.stream.dsl.CountTo
import shuttle.tests.stream.weight
import shuttle.transport.worker.WorkerClientTransport
import shuttle.transport.worker.WorkerServerTransport
import kotlin.test.Test
import kotlin.test.assertEquals

// Shuttle between a page and its worker, through the public transports. A message channel stands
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

    private fun sealed(block: suspend (ShuttleClient<SealedClientEnvironment>) -> Unit) =
        runTest {
            installWorker()

            val serverTransport = WorkerServerTransport()
            val server = ShuttleServer.local(SealedServerEnvironment(), serverTransport)
            val clientTransport = WorkerClientTransport("worker.js")
            val client = ShuttleClient(SealedClientEnvironment(), clientTransport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                clientTransport.close()
                serverTransport.close()
            }
        }

    private fun streams(block: suspend (ShuttleClient<StreamClientEnvironment>) -> Unit) =
        runTest {
            installWorker()

            val serverTransport = WorkerServerTransport()
            val server = ShuttleServer.local(StreamServerEnvironment(), serverTransport)
            val clientTransport = WorkerClientTransport("worker.js")
            val client = ShuttleClient(StreamClientEnvironment(), clientTransport)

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
        const listen = (port, listener) => { port.addEventListener('message', listener); port.start(); };

        globalThis.self = {
            postMessage: (message, transfer) => channel.port2.postMessage(message, transfer),
            addEventListener: (type, listener) => listen(channel.port2, listener),
            removeEventListener: (type, listener) => channel.port2.removeEventListener(type, listener)
        };

        globalThis.Worker = class {
            postMessage(message, transfer) { channel.port1.postMessage(message, transfer); }
            addEventListener(type, listener) { listen(channel.port1, listener); }
            removeEventListener(type, listener) { channel.port1.removeEventListener(type, listener); }
            terminate() { channel.port1.close(); channel.port2.close(); }
        };
    })()"""
)
