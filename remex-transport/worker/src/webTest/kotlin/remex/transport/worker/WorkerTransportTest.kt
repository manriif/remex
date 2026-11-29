@file:OptIn(RemexTransportApi::class)

package remex.transport.worker

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import remex.transport.ClientTransport
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.conformance.TransportConformance
import kotlin.test.Test
import kotlin.test.assertFailsWith

// A message channel stands for the worker: the page posts to one port, the worker listens on the
// other, like on its global scope.
class WorkerTransportTest : TransportConformance<WorkerServerTransport>() {

    override fun transports(block: suspend (ClientTransport, WorkerServerTransport) -> Unit) =
        worker(block)

    // Closing the page, as a failing worker does, ends its connections and refuses new ones.
    @Test
    fun clientClosing() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        client.close()

        assertFailsWith<ConnectionClosedException> { page.receive() }
        assertFailsWith<ConnectionClosedException> { worker.receive() }
        assertFailsWith<IllegalStateException> { client.connect() }
    }

    // A value read as another type fails.
    @Test
    fun mismatch() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        page.send { writeString("text") }

        val message = worker.receive()

        assertFailsWith<IllegalStateException> { message.readInt() }
        assertFailsWith<IllegalStateException> { message.readString() }
    }

    private fun worker(
        block: suspend (WorkerClientTransportImpl, WorkerServerTransport) -> Unit
    ) = runTest {
        val channel = MessageChannel()
        val server = WorkerServerTransportImpl(channel.port2.unsafeCast())

        val client = WorkerClientTransportImpl(channel.port1.unsafeCast()) {
            channel.port1.close()
        }

        // Ports listened to with addEventListener deliver once started.
        channel.port1.start()
        channel.port2.start()

        try {
            block(client, server)
        } finally {
            client.close()
            server.close()
            channel.port2.close()
        }
    }
}
