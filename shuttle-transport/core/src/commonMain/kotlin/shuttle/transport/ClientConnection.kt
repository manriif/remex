package shuttle.transport

// The client tells when the connection has work and when it has none.
// The transport may drop the physical link while idle and resume it later, but only to the same
// server. When it cannot, it closes the connection.
public interface ClientConnection : Connection {

    public fun onActive() {}

    public fun onIdle() {}
}
