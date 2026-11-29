package remex.transport

/**
 * The connection of a server to one of its clients. The server gives the application only its
 * [metadata], so that nothing else sends or receives over the connection.
 *
 * @param M the type of the metadata
 */
public interface ServerConnection<out M> : Connection {

    /**
     * What the transport knows of the client, like the user that a web server authenticated, or
     * `Unit` when it knows nothing.
     */
    public val metadata: M
}
