package shuttle.transport


public interface Connection : AutoCloseable {

    public suspend fun send(message: Sink.() -> Unit)

    public suspend fun receive(): Source
}
