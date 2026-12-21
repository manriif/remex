package remex.transport

/**
 * Thrown by a connection once it is closed, from either side, so that a peer that leaves is told
 * apart from a failure.
 *
 * A client throws it too for what a closed connection gave, like the handle of a resource that is
 * passed to a call after the client connected again.
 */
public class ConnectionClosedException(message: String = "The connection is closed") :
    IllegalStateException(message)
