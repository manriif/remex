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
 *     header(HttpHeaders.Authorization, "Bearer $token")
 * }
 *
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * A dropped socket resumes over another, unless the server forgot the connection or resuming takes
 * longer than [resumeTimeout].
 *
 * @param url the URL of the WebSocket route of the server
 * @param resumeTimeout how long a connection tries to resume over a new socket before it closes
 * @param idleTimeout how long an idle connection keeps its socket, without end by default. It
 * resumes once it is used again.
 * @param request what the request carries for the server, like a header or a parameter
 */
@Suppress("FunctionName")
public fun KtorClientTransport(
    client: HttpClient,
    url: String,
    resumeTimeout: Duration = 30.seconds,
    idleTimeout: Duration = Duration.INFINITE,
    request: HttpRequestBuilder.() -> Unit = {}
): ClientTransport = KtorClientTransportImpl(client, url, resumeTimeout, idleTimeout, request)
