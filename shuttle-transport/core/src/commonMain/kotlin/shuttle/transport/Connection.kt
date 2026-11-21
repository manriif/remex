package shuttle.transport

// Messages both ways, in order. Once the connection is closed, from either side, sending and
// receiving throw ConnectionClosedException.
public interface Connection : AutoCloseable {

    // How many elements a flow crossing the connection runs ahead of its collection, unless the
    // program buffers it otherwise. By default, the capacity kotlinx.coroutines gives
    // Channel.BUFFERED. A connection with more latency needs more to keep a flow going.
    public val flowWindow: Int
        get() = 64

    public suspend fun send(message: Sink.() -> Unit)

    public suspend fun receive(): Source
}
