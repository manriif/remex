/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.transport.ktor.server

import io.ktor.server.websocket.DefaultWebSocketServerSession
import remex.transport.ServerTransport
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The transport of a Ktor server, which serves the WebSocket sessions of the routes that its
 * owner chooses. The Ktor application installs the `WebSockets` plugin, and each route hands its
 * session to the transport, with what it knows of the caller:
 *
 * ```kotlin
 * val transport = KtorServerTransport<Unit>()
 * val server = RemexServer.remote(AppServerEnvironment(), transport)
 *
 * routing {
 *     webSocket("/remex") {
 *         transport.serve(this, metadata = Unit)
 *     }
 * }
 * ```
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
