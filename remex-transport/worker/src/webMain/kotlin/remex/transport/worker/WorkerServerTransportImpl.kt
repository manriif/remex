package remex.transport.worker

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import remex.transport.RemexTransportApi
import remex.transport.ServerConnection
import remex.utils.closeable.AtomicCloseableScope

internal class WorkerServerTransportImpl(private val scope: Endpoint) :
    WorkerServerTransport,
    AtomicCloseableScope() {

    private val accepted = Channel<ServerConnection<Unit>>(Channel.UNLIMITED) { it.close() }
    private val open = mutableListOf<PortConnection>()

    @RemexTransportApi
    override val connections: Flow<ServerConnection<Unit>> = accepted.receiveAsFlow()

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
