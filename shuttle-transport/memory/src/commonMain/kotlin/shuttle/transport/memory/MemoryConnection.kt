package shuttle.transport.memory

import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.channels.ClosedSendChannelException
import shuttle.transport.ClientConnection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import shuttle.transport.Source

// One end of a connection. A message is the list of the values written into it. Both ends share
// their channels and their life, a child job of the transport, so closing either closes both.
internal class MemoryConnection(
    private val incoming: Channel<List<Any>>,
    private val outgoing: Channel<List<Any>>,
    private val life: CompletableJob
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
        val _ = life.complete()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        fun pair(life: CompletableJob): Pair<MemoryConnection, MemoryConnection> {
            val toServer = Channel<List<Any>>(Channel.UNLIMITED)
            val toClient = Channel<List<Any>>(Channel.UNLIMITED)

            life.invokeOnCompletion {
                toServer.close()
                toClient.close()
            }

            val client = MemoryConnection(toClient, toServer, life)
            return client to MemoryConnection(toServer, toClient, life)
        }
    }
}