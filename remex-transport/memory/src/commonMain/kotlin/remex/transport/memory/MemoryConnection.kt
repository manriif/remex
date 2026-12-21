package remex.transport.memory

import kotlinx.coroutines.CompletableJob
import remex.transport.ClientConnection
import remex.transport.ConnectionClosedException
import remex.transport.ServerConnection
import remex.transport.Sink
import remex.transport.Source
import remex.utils.concurrent.SingleConsumerQueue

/**
 * One end of a connection. A message is the values written into it, kept as they are. Both ends
 * share their queues, each read by one loop, and their life, a child job of the transport, so
 * closing either closes both.
 */
internal class MemoryConnection(
    private val incoming: SingleConsumerQueue<MemorySink>,
    private val outgoing: SingleConsumerQueue<MemorySink>,
    private val life: CompletableJob
) : ClientConnection,
    ServerConnection<Unit> {

    override val metadata: Unit
        get() = Unit

    // What the last message took, which the next one has room for at first. Several coroutines
    // send at once, and any of their sizes will do.
    private var kinds = MIN_ROOM
    private var ints = MIN_ROOM
    private var objects = MIN_ROOM

    override suspend fun send(message: Sink.() -> Unit) {
        val sink = MemorySink(kinds, ints, objects)

        sink.use { it.message() }
        kinds = sink.size.coerceIn(MIN_ROOM, MAX_ROOM)
        ints = sink.intCount.coerceIn(MIN_ROOM, MAX_ROOM)
        objects = sink.objectCount.coerceIn(MIN_ROOM, MAX_ROOM)

        if (!outgoing.offer(sink)) {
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

        private const val MIN_ROOM = 8
        private const val MAX_ROOM = 1024

        fun pair(life: CompletableJob): Pair<MemoryConnection, MemoryConnection> {
            val toServer = SingleConsumerQueue<MemorySink>()
            val toClient = SingleConsumerQueue<MemorySink>()

            life.invokeOnCompletion {
                toServer.close()
                toClient.close()
            }

            val client = MemoryConnection(toClient, toServer, life)
            return client to MemoryConnection(toServer, toClient, life)
        }
    }
}
