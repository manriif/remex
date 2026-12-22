# Server

How to run a Remex server: creating it, choosing between a local and a remote one, and what a
session is. [Concepts](concepts.md) tells what a server is for, [Services](services.md) what it
offers, and [Transports](transports.md) how its clients reach it.

## Table of contents

- [A first server](#a-first-server)
- [Local or remote](#local-or-remote)
- [Sessions](#sessions)
- [Parameters](#parameters)
- [Guides](#guides)
- [Things to know](#things-to-know)

## A first server

A server needs two things: a server environment, which lists its services, and a transport, which
brings its clients.

```kotlin
val transport = MemoryTransport()

val server = RemexServer.local(
    environment = AppServerEnvironment { NotesServerService(store) },
    transport = transport
)

// Serves until it is closed
server.close()
server.join()
```

A server serves as soon as it is created. `close()` ends its sessions, and each session closes
the resources that its client held. `join()` suspends until the server ended. The transport stays
open: whoever created it closes it. Until then it still takes connections, so a call that connects
after `close()` waits for a server. That call fails with a `ConnectionClosedException` once the
transport closes.

## Local or remote

`RemexServer` has two factories, which differ by the trust that they put in their clients:

| Factory | For | Limits |
|---|---|---|
| `RemexServer.local` | The clients of the same application, in its process or in its Web Worker | None |
| `RemexServer.remote` | Clients that the server does not know, like over a network | The `ServerLimits` of each connection |

A program is code that the client chooses. A local server runs it freely, since the client is the
application itself. A remote server counts what each program takes, and stops the one that goes
over:

```kotlin
val server = RemexServer.remote(
    environment = AppServerEnvironment { user -> UserNotesServerService(user) },
    transport = transport,
    limits = { user -> ServerLimits(instructions = 1_000_000) }
)
```

[Limits](server/limits.md) tells what a remote server counts.

## Sessions

A client opens a session on each connection. The session starts with a handshake: the version of
the protocol comes first, then the client lists what it knows of its services, and the server
refuses a client that needs what it lacks. [Evolution](services/evolution.md#the-handshake) tells
what the handshake compares.

A session then runs invocations. An invocation is one direct call, or one run of a program. The
session holds what belongs to its client:

- **The programs** that the client installed, so that a later run sends its input alone.
- **The resources** that the client holds, which the session closes when it ends.

When the connection ends, the session ends. So a client that crashes leaves nothing open on the
server.

Each invocation runs on one thread at a time. So the tasks of a program share their variables
without locks, while two invocations run in parallel and share only what the services share.

## Parameters

Both factories take three more parameters:

| Parameter | Default | What it sets |
|---|---|---|
| `coroutineContext` | `Dispatchers.Default` | The context that runs the sessions. On the web, a dispatcher that runs its tasks in turns of the event loop, without waiting for a timer |
| `blockingDispatcher` | `Dispatchers.IO` | The dispatcher of the [blocking functions](services/server-side.md#blocking-functions). JS and Wasm have one thread, and run them in place |
| `observer` | None | What hears about the sessions, for logs and metrics |

## Guides

| Guide | What it tells |
|---|---|
| [Services per connection](server/services-per-connection.md) | How a server gives each client its own services, and checks what it may do |
| [Limits](server/limits.md) | What a remote server counts, and how to set it |
| [The observer](server/observer.md) | How to log and measure what a server does |

## Things to know

- **A local server trusts its clients.** `RemexServer.local` sets no limit: a client may run a
  program that loops forever, or that fills the memory. Use it for a client of the same
  application only, and `RemexServer.remote` for anything that a network reaches.
- **Neither server restricts which functions a client calls.** A client may run any program
  against every function of the services of its connection. Checking what a user may do is the
  work of the service, as [Services per connection](server/services-per-connection.md) shows.
- **Remex limits neither connections nor sessions.** A remote server limits what each session
  does, not how many there are. Bound them where the connections arrive, like in the Ktor route,
  as for any WebSocket, along with the sockets that never send their first message.
- **A program that the server does not hold costs one more round trip.** A client installs a
  program by the hash of its bytecode, and sends the bytecode only when the server asks for it.
  The server keeps the last 64 MiB of bytecode that its clients sent, shared by all its sessions.
  So only a program that it never saw, or dropped, waits for that round trip. A server that holds
  no program at all, like one that just started, asks the clients that connect for the bytecode
  at once, so their first calls do not wait for it either.
- **A session is named by a number that is unique to its server**, not across servers. A log that
  gathers several servers adds the name of the server.
- **A server on JS runs programs slower than one on the JVM**, whose JIT compiles the interpreter.
