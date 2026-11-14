package shuttle.transport.memory

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.channels.ClosedSendChannelException
import shuttle.transport.ClientConnection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import shuttle.transport.Source

// One end of a connection. A message is the list of the values written into it.
internal class MemoryConnection(
    private val incoming: Channel<List<Any>>,
    private val outgoing: Channel<List<Any>>
) : ClientConnection {

    override suspend fun send(message: Sink.() -> Unit) {
        val values = MemorySink().use { it.apply(message).values }

        try {
            outgoing.send(values)
        } catch (_: ClosedSendChannelException) {
            throw ConnectionClosedException()
        }
    }

    override suspend fun receive(): Source = try {
        MemorySource(incoming.receive())
    } catch (_: ClosedReceiveChannelException) {
        throw ConnectionClosedException()
    }

    override fun close() {
        incoming.close()
        outgoing.close()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        fun pair(): Pair<MemoryConnection, MemoryConnection> {
            lateinit var client: MemoryConnection

            val toServer = Channel<List<Any>>(Channel.UNLIMITED) { client.close() }
            val toClient = Channel<List<Any>>(Channel.UNLIMITED) { client.close() }

            client = MemoryConnection(toClient, toServer)
            return client to MemoryConnection(toServer, toClient)
        }
    }
}