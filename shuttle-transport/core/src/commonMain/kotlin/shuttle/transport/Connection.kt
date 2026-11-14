package shuttle.transport

// Messages both ways, in order. Once the connection is closed, from either side, sending and
// receiving throw ConnectionClosedException.
public interface Connection : AutoCloseable {

    public suspend fun send(message: Sink.() -> Unit)

    public suspend fun receive(): Source
}
