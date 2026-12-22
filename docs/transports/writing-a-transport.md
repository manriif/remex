# Writing a transport

The interfaces that a transport implements, and the contract that the client and the server rely
on. [Transports](../transports.md) lists the transports that Remex ships, and
[Design](../design.md#transports) tells how they encode their messages.

A transport carries messages between two sides, in order. Remex never writes bytes: it writes
values, and each transport carries them the way its medium does best. So a transport over a pipe,
a socket or a message port only has to move those values.

## Table of contents

- [The interfaces](#the-interfaces)
- [An example](#an-example)
- [The contract](#the-contract)
- [Testing it](#testing-it)
- [The metadata](#the-metadata)
- [Tuning](#tuning)
- [Reserved functions](#reserved-functions)
- [Things to know](#things-to-know)

## The interfaces

A transport implements the interfaces of `remex-transport-core`:

| Interface | Side | What it does |
|---|---|---|
| `ClientTransport` | Client | `connect()` opens a `ClientConnection` to the server |
| `ServerTransport<M>` | Server | `connections` is the flow of the connections of the clients, as they open |
| `Connection` | Both | `send` writes a message through a `Sink`, and `receive` suspends for the next `Source` |
| `ClientConnection` | Client | `onActive()` and `onIdle()` tell when the client has work |
| `ServerConnection<M>` | Server | `metadata` is what the transport knows of the client |
| `Sink`, `Source` | Both | Write and read the values of one message |

A message is the sequence of the values that its `Sink` wrote: booleans, the numbers, chars,
strings and byte arrays. Its `Source` reads them back in the same order.

## An example

This transport connects a client and a server through two queues, one per direction. `Pipe` is
its medium: a queue of messages, which throws `ConnectionClosedException` once it is closed.

```kotlin
// One end of a connection, which reads a pipe and writes the other
class PipeConnection(
    private val input: Pipe,
    private val output: Pipe
) : ClientConnection,
    ServerConnection<Unit> {

    override val metadata = Unit

    override suspend fun send(message: Sink.() -> Unit) {
        // The message writes its values here, in the calling coroutine
        val sink = PipeSink()
        sink.message()
        sink.sent = true

        output.write(sink.values)
    }

    override suspend fun receive(): Source = PipeSource(input.read())

    override fun close() {
        input.close()
        output.close()
    }
}
```

`PipeSink` keeps the values of one message, and `PipeSource` gives them back:

```kotlin
class PipeSink : Sink {

    val values = mutableListOf<Any>()

    // Set once the message left: a value written later would be lost
    var sent = false

    private fun add(value: Any) {
        check(!sent) { "The message was sent" }
        values += value
    }

    override fun writeInt(value: Int) = add(value)

    // Copied, so that the two sides never share an array
    override fun writeByteArray(value: ByteArray) = add(value.copyOf())

    // And one function for each other type of value
}

class PipeSource(private val values: List<Any>) : Source {

    private var next = 0

    override fun exhausted(): Boolean = next == values.size

    override fun readInt(): Int = values[next++] as Int

    // And one function for each other type of value
}
```

The transport itself opens the connections. The client gets one end, and the server the other,
through the flow of its connections:

```kotlin
class PipeTransport :
    ClientTransport,
    ServerTransport<Unit>,
    AutoCloseable {

    private val opened = Channel<ServerConnection<Unit>>(Channel.UNLIMITED)

    // A transport that several threads connect to guards this list
    private val pipes = mutableListOf<Pipe>()

    @RemexTransportApi
    override val connections: Flow<ServerConnection<Unit>> = opened.receiveAsFlow()

    @RemexTransportApi
    override suspend fun connect(): ClientConnection {
        val toServer = Pipe()
        val toClient = Pipe()

        // Throws once the transport is closed
        opened.send(PipeConnection(input = toServer, output = toClient))
        pipes += listOf(toServer, toClient)

        return PipeConnection(input = toClient, output = toServer)
    }

    // Ends the connections, and takes no new one
    override fun close() {
        opened.close()
        pipes.forEach { it.close() }
    }
}
```

A client and a server then take it like any transport:

```kotlin
val transport = PipeTransport()
val server = RemexServer.local(AppServerEnvironment(), transport)
val client = RemexClient(AppClientEnvironment(), transport)
```

## The contract

- **A connection carries messages both ways, whole and in order.**
- **`send` lets its message write in the calling coroutine, before it suspends.** Remex writes the
  values of a program from the thread that runs it, so a transport does not run the writer later,
  nor on another thread.
- **A message whose writer fails is not sent**, and `send` throws that failure.
- **A received message stays readable while the next ones arrive.** A server reads the arguments
  of a call when its function runs, which may be after later messages came.
- **Every value is read as it was written.** A `Source` gives back the values of its `Sink` in
  their order, with their type. Reading past the last value throws.
- **A closed connection throws `ConnectionClosedException`** from `send` and `receive`, whichever
  side closed it. That exception tells a peer that left apart from a failure. The other side
  still reads the messages that were sent before.
- **A sink takes no value once its message was sent.** A write that comes later throws an
  `IllegalStateException`.
- **Closing the server transport ends its connections**, and a closed one takes no new
  connection: `connect()` throws, or gives a connection that is closed.

## Testing it

`remex-transport-conformance` holds the tests of that contract, the ones that the transports of
Remex pass. The tests of a transport depend on it and extend `TransportConformance`:

```kotlin
// build.gradle.kts
commonTest.dependencies {
    implementation("io.github.manriif.remex:remex-transport-conformance:<version>")
}
```

```kotlin
@OptIn(RemexTransportApi::class)
class PipeTransportTest : TransportConformance<PipeTransport>() {

    // Each test gets a client and a server transport of its own, closed after it
    override fun transports(block: suspend (ClientTransport, PipeTransport) -> Unit) = runTest {
        val transport = PipeTransport()

        try {
            block(transport, transport)
        } finally {
            transport.close()
        }
    }
}
```

Each test of the suite then runs as a test of `PipeTransportTest`, on every target of the
module. The suite closes the server transport, so that one is an `AutoCloseable`, like
`PipeTransport` above, which passes the suite as it is written.

## The metadata

The metadata of a server connection is all that the application receives of it: the server
environment, the limits and the observer get it, and nothing else. It carries what the transport
knows of the client, like the user that a route authenticated. A transport that knows nothing
uses `Unit`, like the memory and worker transports.

## Tuning

- **`flowWindow`** is how many elements a flow that crosses the connection runs ahead of its
  collection. It is 64 by default. A flow waits a round trip for each grant of its collector, so
  a connection with more latency than memory raises it, as the Ktor one does to 1,024.
- **`onIdle()` and `onActive()`** let a client connection drop its physical link while it has no
  work, and bring it back, as long as it reaches the same server. A transport that cannot resume
  closes the connection instead.

## Reserved functions

`connect()` and `connections` need the opt-in `@RemexTransportApi`. An application only hands its
transport to the client or to the server, and the opt-in keeps it from reaching a connection by
mistake. A transport marks its overrides of both with `@RemexTransportApi`, as `PipeTransport`
does above, which keeps them reserved on its own classes.

Code that drives connections itself, like the tests of a transport, opts in with
`@OptIn(RemexTransportApi::class)`.

## Things to know

- **A transport that copies nothing shares its mutable values.** The memory transport hands a
  `ByteArray` to the other side as it is. A transport that keeps values instead of encoding them
  either copies the arrays, or tells its users that both sides share them.
- **A transport does not limit what it carries by itself.** A server that a network reaches needs
  a largest message, like the `maxMessageSize` of the Ktor transport. Otherwise one message fills
  its memory before any limit of the server counts.
- **The suite runs on JUnit 4 on the JVM and on Android.** Its tests are written once in common
  code, and Kotlin binds them to one test framework per platform. A module whose JVM tests run on
  JUnit 5 adds the vintage engine to run them.
