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
import io.ktor.client.request.HttpRequestBuilder
import remex.transport.ClientTransport
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Creates a transport that connects to a Remex server over WebSockets, through a Ktor [client]
 * that installed the WebSockets plugin.
 *
 * ```kotlin
 * val transport = KtorClientTransport(httpClient, "wss://example.com/remex") {
 *     // Suspends until the application has its token
 *     bearerAuth(tokens.await())
 * }
 *
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * A dropped socket resumes over another, unless the server forgot the connection or resuming takes
 * longer than [resumeTimeout].
 *
 * The [request] runs for each socket, the first one and those that resume the connection, so it
 * may give a newer token each time. It may suspend, like to wait for that token. A transport is
 * then created before the token exists, and its first connection waits for it.
 *
 * @param url the URL of the WebSocket route of the server
 * @param resumeTimeout how long a connection tries to resume over a new socket before it closes
 * @param idleTimeout how long an idle connection keeps its socket, without end by default. It
 * resumes once it is used again.
 * @param request what the request of each socket carries for the server, like a header or a
 * parameter
 */
@Suppress("FunctionName")
public fun KtorClientTransport(
    client: HttpClient,
    url: String,
    resumeTimeout: Duration = 30.seconds,
    idleTimeout: Duration = Duration.INFINITE,
    request: suspend HttpRequestBuilder.() -> Unit = {}
): ClientTransport = KtorClientTransportImpl(client, url, resumeTimeout, idleTimeout, request)
