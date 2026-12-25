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
package remex.transport.ktor.client

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.takeFrom
import io.ktor.websocket.WebSocketSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.ktor.internal.Handshake
import remex.transport.ktor.internal.ResumeRefusedException
import remex.transport.ktor.internal.WebSocketConnection
import remex.transport.ktor.internal.receiveHandshake
import remex.transport.ktor.internal.sendHello
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The transport that [KtorClientTransport] creates.
 */
internal class KtorClientTransportImpl(
    private val client: HttpClient,
    private val url: String,
    private val resumeTimeout: Duration,
    private val idleTimeout: Duration,
    private val request: suspend HttpRequestBuilder.() -> Unit
) : ClientTransport {

    // A server refusing a new connection, like a closed one, gives a closed connection.
    @RemexTransportApi
    override suspend fun connect(): ClientConnection {
        val [session, welcome] = try {
            open(token = ByteArray(0), received = 0)
        } catch (_: ResumeRefusedException) {
            throw ConnectionClosedException()
        }

        val connection = KtorClientConnection(welcome.token)

        connection.start(session, welcome)
        return connection
    }

    // A socket the server welcomed. A socket dying meanwhile cancels what it was doing, which is
    // no cancellation of this side, so it fails like a closed connection.
    private suspend fun open(token: ByteArray, received: Long): Pair<WebSocketSession, Handshake> {
        val prepared = prepare()
        val session = client.webSocketSession { takeFrom(prepared) }

        return try {
            session.sendHello(token, received)
            session to session.receiveHandshake()
        } catch (cause: Throwable) {
            session.cancel()
            currentCoroutineContext().ensureActive()

            throw if (cause is CancellationException) ConnectionClosedException() else cause
        }
    }

    // The request may suspend, like to wait for a token, which the block that Ktor takes cannot.
    // So it is built apart, on a builder set up like the one of Ktor's webSocketSession(url),
    // then copied into that one.
    private suspend fun prepare(): HttpRequestBuilder {
        val builder = HttpRequestBuilder()

        builder.url {
            protocol = URLProtocol.WS
            port = protocol.defaultPort
        }

        builder.url.takeFrom(url)
        builder.request()

        return builder
    }

    ///////////////////////////////////////////////////////////////////////////
    // Connection
    ///////////////////////////////////////////////////////////////////////////

    private inner class KtorClientConnection(token: ByteArray) :
        WebSocketConnection(token),
        ClientConnection {

        private val resuming = Mutex()

        // Whether the connection closed its idle socket, and the wait before it does.
        @Volatile
        private var parked = false

        @Volatile
        private var idling: Job? = null

        suspend fun start(session: WebSocketSession, welcome: Handshake) {
            attach(session, welcome)
            scope.launch { read(session) }
        }

        override fun lost(attachment: Long) {
            if (!parked) {
                scope.launch { resume() }
            }
        }

        override fun onIdle() {
            if (idleTimeout.isInfinite()) {
                return
            }

            idling = scope.launch {
                delay(idleTimeout)

                parked = true
                detach()
            }
        }

        override fun onActive() {
            idling?.cancel()

            if (parked) {
                parked = false
                scope.launch { resume() }
            }
        }

        // Opens sockets until the server welcomes one back, then goes on over it. A server that
        // forgot the connection, or the time running out, ends it.
        private suspend fun resume() {
            if (!resuming.tryLock()) {
                return
            }

            try {
                val deadline = TimeSource.Monotonic.markNow() + resumeTimeout
                var pause = FirstPause

                while (!closed && deadline.hasNotPassedNow()) {
                    try {
                        val [session, welcome] = open(token, received())
                        return start(session, welcome)
                    } catch (cause: CancellationException) {
                        throw cause
                    } catch (_: ResumeRefusedException) {
                        break
                    } catch (_: Exception) {
                        delay(pause)
                        pause = (pause * 2).coerceAtMost(LastPause)
                    }
                }

                end()
            } finally {
                resuming.unlock()
            }
        }
    }
}

// The pauses between two attempts to resume, doubling from the first up to the last.
private val FirstPause = 100.milliseconds
private val LastPause = 5.seconds
