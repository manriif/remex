package shuttle.transport.ktor.server

import io.ktor.server.application.ApplicationCall
import io.ktor.server.websocket.DefaultWebSocketServerSession
import shuttle.transport.Connection
import shuttle.transport.ServerTransport
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// The transport of a Ktor server, which serves the WebSocket sessions of the routes the owner
// chooses, like `webSocket("/shuttle") { transport.serve(this, metadata) }`. A message over
// maxMessageSize bytes closes its connection. A connection whose socket dropped waits
// resumeTimeout for its client to resume it over another. Closing the transport closes its
// connections and refuses new ones.
public interface KtorServerTransport<M> :
    AutoCloseable,
    ServerTransport<KtorConnection<M>> {

    // Suspends until the socket of the session drops, or its connection closes. The metadata goes
    // with the connection the session opens, like the user its call authenticated. A session
    // resuming a connection keeps the metadata the connection opened with.
    public suspend fun serve(session: DefaultWebSocketServerSession, metadata: M)
}

// A connection of a Ktor server, with the call that opened it: its headers, its principal and its
// attributes. Its metadata is computed once by its route, and shared by the services built for it.
public interface KtorConnection<out M> : Connection {

    public val call: ApplicationCall
    public val metadata: M
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <M> KtorServerTransport(
    maxMessageSize: Long = DEFAULT_MAX_MESSAGE_SIZE,
    resumeTimeout: Duration = 30.seconds
): KtorServerTransport<M> = KtorServerTransportImpl(maxMessageSize, resumeTimeout)

private const val DEFAULT_MAX_MESSAGE_SIZE = 16L * 1024 * 1024
