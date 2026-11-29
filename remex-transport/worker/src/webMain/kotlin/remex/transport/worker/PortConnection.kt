package remex.transport.worker

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import remex.transport.ClientConnection
import remex.transport.ConnectionClosedException
import remex.transport.ServerConnection
import remex.transport.Sink
import remex.transport.Source

/**
 * A connection over a message port: each message one JS array of its values, a null message its
 * end. Closing either side ends both, after the messages sent before. A page or a worker runs on
 * one thread, so its state needs no lock.
 */
internal class PortConnection(
    private val port: MessagePort,
    private val onEnd: (PortConnection) -> Unit
) : ClientConnection,
    ServerConnection<Unit> {

    override val metadata: Unit
        get() = Unit

    private val incoming = Channel<JsArray<JsAny?>>(Channel.UNLIMITED)
    private var ended = false

    init {
        port.onmessage = { event ->
            val data = event.data

            if (data != null && isArray(data)) {
                @Suppress("RemoveExplicitTypeArguments")
                val _ = incoming.trySend(data.unsafeCast<JsArray<JsAny?>>())
            } else {
                end()
            }
        }
    }

    override suspend fun send(message: Sink.() -> Unit) {
        if (ended) {
            throw ConnectionClosedException()
        }

        val values = ArraySink().use { it.apply(message).values }
        port.postMessage(values)
    }

    override suspend fun receive(): Source = try {
        ArraySource(incoming.receive())
    } catch (_: ClosedReceiveChannelException) {
        throw ConnectionClosedException()
    }

    // Tells the other side, then ends this one.
    override fun close() {
        if (!ended) {
            port.postMessage(null)
            end()
        }
    }

    private fun end() {
        if (!ended) {
            ended = true
            port.close()
            incoming.close()
            onEnd(this)
        }
    }
}
