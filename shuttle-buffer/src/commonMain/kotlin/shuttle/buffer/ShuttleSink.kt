package shuttle.buffer

/**
 * Accepts data.
 *
 * The owner is responsible for calling [flush] according to its dispatching strategy. However, the
 * [ShuttleSink] implementation is free to dispatch inputs passed to a [ShuttleWriter] write
 * function at any time without having to wait for a call to [flush].
 */
public interface ShuttleSink : ShuttleWriter {

    /**
     * Persists any pending data.
     */
    public suspend fun flush()
}