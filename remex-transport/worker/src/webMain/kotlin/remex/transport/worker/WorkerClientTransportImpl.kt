package remex.transport.worker

import kotlinx.coroutines.CompletableDeferred
import remex.transport.ClientConnection
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.utils.closeable.AtomicCloseableScope

/**
 * The worker tells when its server listens, so no connection is posted before, and when it
 * closes, so a new connection fails instead of waiting forever.
 */
internal class WorkerClientTransportImpl(
    private val worker: Endpoint,
    private val end: () -> Unit
) : WorkerClientTransport,
    AtomicCloseableScope() {

    private val ready = CompletableDeferred<Unit>()
    private val connections = mutableListOf<PortConnection>()
    private var refused = false

    private val listener = messageListener { event ->
        when {
            isMarker(event.data, READY) -> ready.complete(Unit)
            isMarker(event.data, CLOSED) -> refuse()
        }
    }

    init {
        worker.addEventListener("message", listener)
    }

    @RemexTransportApi
    override suspend fun connect(): ClientConnection {
        ready.await()

        if (refused) {
            throw ConnectionClosedException()
        }

        return notClosed({ "Transport is closed" }) {
            val channel = MessageChannel()
            val connection = PortConnection(channel.port1) { connections -= it }

            connections += connection
            worker.postMessage(CONNECT.toJsString(), transferred(channel.port2))
            connection
        }
    }

    // The server ended the connections it accepted. One posted while it closed is never accepted,
    // so it ends here.
    private fun refuse() {
        refused = true
        connections.toList().forEach { it.close() }
    }

    override fun onClose() {
        worker.removeEventListener("message", listener)
        ready.completeExceptionally(IllegalStateException("Transport is closed"))
        connections.toList().forEach { it.close() }
        end()
    }
}