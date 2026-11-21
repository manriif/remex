package shuttle.transport

import kotlinx.coroutines.flow.Flow

// Gives the connections of its clients, typed by what it tells of them, like the call that opened
// a connection of a web server.
public interface ServerTransport<out C : Connection> {

    public val connections: Flow<C>
}
