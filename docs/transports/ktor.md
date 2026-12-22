# The Ktor transport

How a client and a server talk over a network, through the WebSockets of Ktor, and what happens
when a socket drops. [Transports](../transports.md) compares the transports, and [Services per
connection](../server/services-per-connection.md) tells how a server uses what a route knows of
its client.

The Ktor transport carries the messages of Remex over a WebSocket, between a Ktor client and a
Ktor server that both installed the `WebSockets` plugin. The application keeps its Ktor setup:
its engine, its routes, its authentication.

## Table of contents

- [The server](#the-server)
- [The client](#the-client)
- [Parameters](#parameters)
- [When a socket drops](#when-a-socket-drops)
- [Things to know](#things-to-know)

## The server

```kotlin
val transport = KtorServerTransport<User>()

val server = RemexServer.remote(
    environment = AppServerEnvironment { user -> UserNotesServerService(user) },
    transport = transport
)

// In the Ktor application
install(WebSockets)

routing {
    webSocket("/remex") {
        transport.serve(this, metadata = userOf(call))
    }
}
```

The route chooses the path, checks who calls, and hands the socket to the transport with a
metadata, here a `User`. `serve` suspends while its socket is open. A server that knows nothing
of its clients uses `KtorServerTransport<Unit>()` and `metadata = Unit`.

A server that a network reaches is a `RemexServer.remote`, which
[limits](../server/limits.md) what each client takes.

## The client

```kotlin
val http = HttpClient {
    install(WebSockets)
}

val transport = KtorClientTransport(http, "wss://example.com/remex") {
    // What each request carries, like a token that the application gets later
    bearerAuth(tokens.await())
}

val client = RemexClient(AppClientEnvironment(), transport)
```

The client connects at its first call. The last parameter of `KtorClientTransport` builds the
request of each socket, so the server knows who connects. It is a suspend lambda on Ktor's
`HttpRequestBuilder`. So a transport is created before its token exists, like at the start of an
application, and the first call waits for it. A socket that resumes the connection runs the
lambda again, and may carry a newer token.

## Parameters

| Parameter | Side | Default | What it sets |
|---|---|---:|---|
| `maxMessageSize` | Server | 16 MiB | The largest message. A larger one closes its connection |
| `resumeTimeout` | Server | 30 s | How long a connection whose socket dropped waits for its client |
| `resumeTimeout` | Client | 30 s | How long a connection tries to resume over a new socket |
| `idleTimeout` | Client | None | How long an idle connection keeps its socket |
| `request` | Client | Nothing | What the request of each socket carries, like a header |

## When a socket drops

A network drops sockets: a phone changes of antenna, a proxy closes what looks idle. The Ktor
transport keeps the connection alive across such a drop. Each side numbers its messages and
keeps the ones that the other did not acknowledge. A client whose socket drops opens a new one
and presents the token of its connection. Both sides then send again what the other missed, and
the calls, the flows and the resources of the client go on, unaware.

Resuming has an end. A server that restarted, or that waited longer than its `resumeTimeout`,
forgot the connection. It refuses the token: the session ended and closed what the client held,
and the next call of the client opens a new session.

With an `idleTimeout`, a client closes the socket of a connection that has no work, and opens one
again when it is used, within the `resumeTimeout` of the server. It saves sockets on a server
with many quiet clients.

## Things to know

- **A lost session loses what it held.** After a resume that failed, the handles of the client
  are dead and its flows stopped. Open the resources again, and collect again.
- **A connection waits when the other side does not acknowledge.** A side keeps at most 65,536
  messages or 16 MiB that the other did not acknowledge. Past that, its sends wait. So a client
  that stops reading stalls its own calls only.
- **A message over `maxMessageSize` ends its connection**, like any broken rule of the protocol.
  It does not resume. A program is one message, so a very large program needs a larger limit on
  the server.
- **Ktor carries strings in UTF-8, which cannot carry a lone surrogate.** A string that holds half
  of a surrogate pair is changed on its way, as Kotlin's `encodeToByteArray` changes it on the
  platform that sends: into `?` on the JVM and Android, into the replacement char U+FFFD
  elsewhere. The memory and worker transports keep such a string as it is.
- **A resumed socket keeps the metadata of its connection.** The route computes a metadata for
  each socket, and the transport drops the one of a resume. So a change of rights takes effect
  when the client opens a new connection.
- **Remex bounds neither the connections nor the sessions.** Limit them in the route, as for any
  WebSocket, along with the sockets that never send their first message.
- **A flow runs further ahead over Ktor**, by 1,024 elements where the other transports give 64,
  since each grant of the collector takes a round trip. [Flows](../services/flows.md) tells what
  the window is.
- **Ktor does not run on Wasm WASI.** The Ktor transport has every target but `wasmWasi`.
