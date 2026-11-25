package shuttle.transport.memory

import kotlinx.coroutines.CompletableJob
import shuttle.transport.ClientConnection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import shuttle.transport.Source
import shuttle.utils.concurrent.SingleConsumerQueue

// One end of a connection. A message is the list of the values written into it. Both ends share
// their queues, each read by one loop, and their life, a child job of the transport, so closing
// either closes both.
internal class MemoryConnection(
    private val incoming: SingleConsumerQueue<List<Any>>,
    private val outgoing: SingleConsumerQueue<List<Any>>,
    private val life: CompletableJob
) : ClientConnection {

    override suspend fun send(message: Sink.() -> Unit) {
        val values = MemorySink().use { it.apply(message).values }

        if (!outgoing.offer(values)) {
            throw ConnectionClosedException()
        }
    }

    override suspend fun receive(): Source =
        MemorySource(incoming.take() ?: throw ConnectionClosedException())

    override fun close() {
        val _ = life.complete()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        fun pair(life: CompletableJob): Pair<MemoryConnection, MemoryConnection> {
            val toServer = SingleConsumerQueue<List<Any>>()
            val toClient = SingleConsumerQueue<List<Any>>()

            life.invokeOnCompletion {
                toServer.close()
                toClient.close()
            }

            val client = MemoryConnection(toClient, toServer, life)
            return client to MemoryConnection(toServer, toClient, life)
        }
    }
}