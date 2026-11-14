package shuttle.transport

// What a connection throws once closed, from either side, so a peer leaving is told apart from a
// failure.
public class ConnectionClosedException : IllegalStateException("The connection is closed")
