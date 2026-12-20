# Transports

How a client reaches its server: what a transport is, which one to choose, and the memory
transport. [Server](server.md) tells how a server uses its transport, and the guides listed
[below](#guides) develop the worker and the Ktor transports.

A transport carries the messages between a client and its server. The client and the server each
take one when they are created, and never deal with connections themselves. Changing where the
server runs means changing the transport, and nothing else.

## Choosing a transport

| Transport | Module | Targets | For |
|---|---|---|---|
| Memory | `remex-transport-memory` | All | A client and a server in the same process |
| Worker | `remex-transport-worker` | `js` and `wasmJs`, in a browser | A page and the server that its Web Worker runs |
| Ktor | `remex-transport-ktor-client`, `remex-transport-ktor-server` | All but `wasmWasi` | A client and a server over a network, through WebSockets |

A project with other needs, like a pipe between two processes, [writes its
own](transports/writing-a-transport.md).

## The memory transport

The memory transport connects a client and a server of the same process. One object is both
sides:

```kotlin
val transport = MemoryTransport()

val server = RemexServer.local(AppServerEnvironment(), transport)
val client = RemexClient(AppClientEnvironment(), transport)

// When the application is done
client.close()
server.close()
transport.close()
```

Its messages keep their values as they are, without any encoding, so it copies nothing. It fits
the tests of a service, and an application that runs its server in its own process to keep one
way of calling it on every platform.

Closing the transport closes its connections and refuses new ones.

## What every transport guarantees

- **Messages arrive whole and in order**, both ways.
- **A connection that ends is told to both sides.** The calls in flight fail with a
  `ConnectionClosedException`, and the session of the server ends, which closes the resources of
  its client.
- **The owner of a transport closes it.** Closing a client or a server leaves its transport open,
  since one transport may serve several of them over its life.

The transports differ by what a message costs, and by what they know of a client: the Ktor
transport attaches a [metadata](server/services-per-connection.md#the-metadata) to each
connection, like the user of a route, while the memory and worker transports know nothing more
than the application itself.

## Guides

| Guide | What it tells |
|---|---|
| [Worker](transports/worker.md) | How a page starts a Web Worker and reaches the server that it runs |
| [Ktor](transports/ktor.md) | How a client and a server talk over WebSockets, and what happens when a socket drops |
| [Writing a transport](transports/writing-a-transport.md) | The interfaces that a transport implements, and their contract |

[Design](design.md#transports) tells how each transport encodes its messages.

## Things to know

- **A client connects at its first call**, not when it is created. A wrong address or a server
  that is down shows at that call.
- **A byte array crosses the memory transport as the same array.** That transport keeps the
  values of a message as they are. So the `ByteArray` that a server function returns is the very
  array that the client receives, and changing it on one side changes it for the other. Numbers
  and strings cannot change, so only byte arrays show it. Copy an array with `copyOf()` before
  changing it. The other transports always build a new one.
- **Remex bounds no connection.** How many clients connect, and how long an idle one stays, are
  decided where the connections arrive, like in the route of the Ktor server.
