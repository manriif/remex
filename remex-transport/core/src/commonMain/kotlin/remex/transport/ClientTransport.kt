package remex.transport

/**
 * Opens the connection of a client to its server.
 */
public interface ClientTransport {

    /**
     * Opens a connection to the server.
     */
    @RemexTransportApi
    public suspend fun connect(): ClientConnection
}
