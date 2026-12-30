# The worker transport

How a page of a browser starts a Web Worker and reaches the Remex server that the worker runs.
[Transports](../transports.md) compares the transports, and [Server](../server.md) tells how to
create the server.

A Web Worker runs a script on another thread than its page. Work done there does not freeze the
page, but the two share no memory: they exchange messages. The worker transport turns that
exchange into the calls and the programs of Remex, so a library writes its heavy work once, as a
service, and serves it from a worker.

## The worker

The worker is a script of its own: an executable of the `js` or `wasmJs` target whose `main`
creates the server.

```kotlin
// The main of the worker script
fun main() {
    val server = RemexServer.local(AppServerEnvironment(), WorkerServerTransport())
}
```

`WorkerServerTransport()` listens to the page, then tells it that the server is ready. A local
server fits, since the page and its worker are one application.

The [Koworker](https://github.com/manriif/koworker) Gradle plugin builds the script of a worker
from the Kotlin code of a module, and generates a `WorkerScript` for it, like
`WorkerScripts.Notes`. Its README tells how to declare a worker.

## The page

The page starts the worker from its script, and gets the transport of its client:

```kotlin
val transport = WorkerClientTransport(WorkerScripts.Notes)
val client = RemexClient(AppClientEnvironment(), transport)

val notes = client.search("kotlin")
```

The worker takes the name of its script, which the tools of the browser show. A page that starts
several workers of one script names each of them, as in
`WorkerClientTransport(WorkerScripts.Notes, name = "notes-1")`.

A script that Koworker does not build starts from its URL, as in
`WorkerClientTransport("worker.js")`. There, `module = true` starts the script as a module, which
the output of Kotlin/Wasm needs, like the output of Kotlin/JS built with ES modules, and `name`
names the worker.

## Its life

- **The page waits for the worker.** A call made before the worker told that it is ready waits
  for it.
- **Closing the transport of the page ends the worker.** The browser stops the script, and its
  server with it.
- **Closing the server tells the page.** Connecting then fails, and the page starts another
  worker if it needs one.
- **A worker that fails closes the transport of its page.** The calls in flight fail, like on any
  closed connection.

Each connection gets a message channel of its own, whose port the worker receives. On the worker
itself, the transport only adds listeners, and reads no message but its own markers. So the other
messages that the page and the worker exchange stay their own.

## Things to know

- **A worker that stops without an error leaves its calls waiting.** A worker that the browser
  stops, or that closes itself before its server, gives the page no event, unlike a worker that
  fails. Close the server of a worker before the worker, and set a timeout on the calls of a page
  that must not wait forever.
- **The worker transport runs in a browser only**, on `js` and `wasmJs`.
- **A worker has one thread.** A `@Blocking` function runs in place there, and a function that
  computes for long holds every program of the server while it runs.
- **A message alone waits for the end of its turn of the event loop.** The messages that a side
  sends in one turn leave together, which makes a burst cheap. [Design](../design.md#transports)
  tells how a message is packed.
