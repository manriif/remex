package shuttle.transport.worker

import kotlinx.coroutines.CompletableDeferred
import shuttle.transport.ClientConnection
import shuttle.utils.closeable.AtomicCloseableScope

// The worker tells when its server listens, so no connection is posted before.
internal class WorkerClientTransportImpl(
    private val worker: Endpoint,
    private val end: () -> Unit
) : WorkerClientTransport,
    AtomicCloseableScope() {

    private val ready = CompletableDeferred<Unit>()
    private val connections = mutableListOf<PortConnection>()

    private val listener = messageListener { event ->
        if (isMarker(event.data, READY)) {
            val _ = ready.complete(Unit)
        }
    }

    init {
        worker.addEventListener("message", listener)
    }

    override suspend fun connect(): ClientConnection {
        ready.await()

        return notClosed({ "Transport is closed" }) {
            val channel = MessageChannel()
            val connection = PortConnection(channel.port1) { connections -= it }

            connections += connection
            worker.postMessage(CONNECT.toJsString(), transferred(channel.port2))
            connection
        }
    }

    override fun onClose() {
        worker.removeEventListener("message", listener)
        ready.completeExceptionally(IllegalStateException("Transport is closed"))
        connections.toList().forEach { it.close() }
        end()
    }
}