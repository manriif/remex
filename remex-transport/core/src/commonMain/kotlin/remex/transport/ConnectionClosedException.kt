package remex.transport

/**
 * Thrown by a connection once it is closed, from either side, so that a peer that leaves is told
 * apart from a failure.
 */
public class ConnectionClosedException : IllegalStateException("The connection is closed")
