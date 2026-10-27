package shuttle.transport.memory

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import shuttle.transport.ClientConnection
import shuttle.transport.Connection
import shuttle.utils.closeable.AtomicCloseableScope

internal class MemoryTransportImpl :
    MemoryTransport,
    AtomicCloseableScope() {

    private val accepted = Channel<Connection>(Channel.UNLIMITED) { it.close() }
    override val connections: Flow<Connection> = accepted.receiveAsFlow()

    private val job = Job()

    override suspend fun connect(): ClientConnection = notClosed({ "Transport is closed" }) {
        val (client, server) = MemoryConnection.pair()
        job.invokeOnCompletion { client.close() }

        accepted.send(server)
        client
    }

    override fun onClose() {
        accepted.close()
        job.cancel()
    }
}
