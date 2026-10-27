package shuttle.transport.memory

import kotlinx.coroutines.channels.Channel
import shuttle.transport.ClientConnection
import shuttle.transport.Sink
import shuttle.transport.Source

// One end of a connection. A message is the list of the values written into it.
internal class MemoryConnection(
    private val incoming: Channel<List<Any>>,
    private val outgoing: Channel<List<Any>>
) : ClientConnection {

    override suspend fun send(message: Sink.() -> Unit) {
        outgoing.send(MemorySink().use { it.apply(message).values })
    }

    override suspend fun receive(): Source = MemorySource(incoming.receive())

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