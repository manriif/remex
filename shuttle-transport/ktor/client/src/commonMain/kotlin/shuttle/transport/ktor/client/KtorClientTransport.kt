package shuttle.transport.ktor.client

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import shuttle.transport.ClientTransport
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Connects over WebSockets, through a client that installed Ktor's WebSockets plugin. The request
// carries what the server asks for, like a header or a parameter.
// A dropped socket resumes over another, unless the server forgot the connection or resuming
// takes longer than resumeTimeout. An idle connection closes its socket after idleTimeout,
// without end by default, and resumes once used again.
public fun KtorClientTransport(
    client: HttpClient,
    url: String,
    resumeTimeout: Duration = 30.seconds,
    idleTimeout: Duration = Duration.INFINITE,
    request: HttpRequestBuilder.() -> Unit = {}
): ClientTransport = KtorClientTransportImpl(client, url, request, resumeTimeout, idleTimeout)
