package remex.transport.memory

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import remex.transport.ClientConnection
import remex.transport.RemexTransportApi
import remex.transport.ServerConnection
import remex.utils.closeable.AtomicCloseableScope

internal class MemoryTransportImpl :
    MemoryTransport,
    AtomicCloseableScope() {

    private val accepted = Channel<ServerConnection<Unit>>(Channel.UNLIMITED) { it.close() }

    @RemexTransportApi
    override val connections: Flow<ServerConnection<Unit>> = accepted.receiveAsFlow()

    private val job = Job()

    @RemexTransportApi
    override suspend fun connect(): ClientConnection = notClosed({ "Transport is closed" }) {
        val [client, server] = MemoryConnection.pair(Job(job))
        accepted.send(server)

        client
    }

    override fun onClose() {
        accepted.close()
        job.cancel()
    }
}
