package remex.transport

/**
 * A connection between a client and a server, which carries messages both ways, in order.
 *
 * Once the connection is closed, from either side, sending and receiving throw
 * [ConnectionClosedException].
 */
public interface Connection : AutoCloseable {

    /**
     * How many elements a flow that crosses the connection runs ahead of its collection, unless
     * the program buffers it otherwise.
     *
     * By default, it is 64, the capacity that kotlinx.coroutines gives `Channel.BUFFERED`. A
     * connection with more latency needs more to keep a flow going.
     */
    public val flowWindow: Int
        get() = 64

    /**
     * Sends a message, whose values [message] writes. It writes them in the calling coroutine,
     * before the call suspends. A [message] that fails sends nothing, and its failure is thrown.
     *
     * @throws ConnectionClosedException if the connection is closed
     */
    public suspend fun send(message: Sink.() -> Unit)

    /**
     * Suspends until a message arrives, and returns it. The message stays readable while the
     * connection receives the next ones, since its receiver may read it later.
     *
     * @throws ConnectionClosedException if the connection is closed
     */
    public suspend fun receive(): Source
}
