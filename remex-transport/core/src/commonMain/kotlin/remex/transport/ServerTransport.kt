package remex.transport

import kotlinx.coroutines.flow.Flow

/**
 * Gives a server the connections of its clients.
 *
 * @param M the type of the metadata of the connections
 */
public interface ServerTransport<out M> {

    /**
     * The connections of the clients, as they open.
     */
    @RemexTransportApi
    public val connections: Flow<ServerConnection<M>>
}
