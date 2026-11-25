package remex.transport.memory

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import remex.transport.ClientConnection
import remex.transport.Connection
import remex.utils.closeable.AtomicCloseableScope

internal class MemoryTransportImpl :
    MemoryTransport,
    AtomicCloseableScope() {

    private val accepted = Channel<Connection>(Channel.UNLIMITED) { it.close() }
    override val connections: Flow<Connection> = accepted.receiveAsFlow()

    private val job = Job()

    override suspend fun connect(): ClientConnection = notClosed({ "Transport is closed" }) {
        val (client, server) = MemoryConnection.pair(Job(job))
        accepted.send(server)

        client
    }

    override fun onClose() {
        accepted.close()
        job.cancel()
    }
}
