package shuttle.transport.worker

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import shuttle.transport.Connection
import shuttle.utils.closeable.AtomicCloseableScope

internal class WorkerServerTransportImpl(private val scope: Endpoint) :
    WorkerServerTransport,
    AtomicCloseableScope() {

    private val accepted = Channel<Connection>(Channel.UNLIMITED) { it.close() }
    private val open = mutableListOf<PortConnection>()

    override val connections: Flow<Connection> = accepted.receiveAsFlow()

    private val listener = messageListener { event ->
        val port = firstPort(event)

        if (isMarker(event.data, CONNECT) && port != null) {
            accept(port)
        }
    }

    init {
        scope.addEventListener("message", listener)
        scope.postMessage(READY.toJsString(), JsArray())
    }

    private fun accept(port: MessagePort) {
        val connection = PortConnection(port) { open -= it }

        open += connection
        val _ = accepted.trySend(connection)
    }

    override fun onClose() {
        scope.removeEventListener("message", listener)
        scope.postMessage(CLOSED.toJsString(), JsArray())
        accepted.close()
        open.toList().forEach { it.close() }
    }
}
