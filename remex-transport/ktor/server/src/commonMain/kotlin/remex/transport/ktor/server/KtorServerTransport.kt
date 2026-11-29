package remex.transport.ktor.server

import io.ktor.server.websocket.DefaultWebSocketServerSession
import remex.transport.ServerTransport
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The transport of a Ktor server, which serves the WebSocket sessions of the routes that its
 * owner chooses, like `webSocket("/remex") { transport.serve(this, metadata) }`.
 *
 * Closing the transport closes its connections and refuses new ones.
 *
 * @param M the type of the metadata of a connection
 */
public interface KtorServerTransport<M> :
    AutoCloseable,
    ServerTransport<M> {

    /**
     * Serves a WebSocket session. Suspends until its socket drops, or its connection closes.
     *
     * A session that resumes a connection keeps the metadata that the connection opened with.
     *
     * @param metadata what goes with the connection that the session opens, like the user that its
     * call authenticated
     */
    public suspend fun serve(session: DefaultWebSocketServerSession, metadata: M)
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

private const val DEFAULT_MAX_MESSAGE_SIZE = 16L * 1024 * 1024

/**
 * Creates the transport of a Ktor server.
 *
 * @param maxMessageSize how many bytes a message holds at most. A larger one closes its
 * connection.
 * @param resumeTimeout how long a connection whose socket dropped waits for its client to resume
 * it over another
 */
public fun <M> KtorServerTransport(
    maxMessageSize: Long = DEFAULT_MAX_MESSAGE_SIZE,
    resumeTimeout: Duration = 30.seconds
): KtorServerTransport<M> = KtorServerTransportImpl(maxMessageSize, resumeTimeout)
