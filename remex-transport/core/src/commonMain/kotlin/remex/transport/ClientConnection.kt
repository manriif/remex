package remex.transport

/**
 * The connection of a client, which tells the transport when it has work and when it has none.
 * Both functions do nothing unless they are overridden.
 *
 * The transport may drop the physical link while the connection is idle, and resume it later, but
 * only to the same server. When it cannot, it closes the connection.
 */
public interface ClientConnection : Connection {

    /**
     * Called when the client has work again on the connection.
     */
    public fun onActive() {}

    /**
     * Called when the client has no work left on the connection.
     */
    public fun onIdle() {}
}
