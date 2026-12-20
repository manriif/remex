# The server side

How a server implements a service: the class marked `@ServerService`, the shape of its functions,
and the functions that block a thread. [Services](../services.md) tells how the service is
declared, and [Server](../server.md) how to run the server that offers it.

## Table of contents

- [Implementing a service](#implementing-a-service)
- [Where a function runs](#where-a-function-runs)
- [Blocking functions](#blocking-functions)
- [Sharing or extending a server service](#sharing-or-extending-a-server-service)
- [Things to know](#things-to-know)

## Implementing a service

A class marked `@ServerService` implements a service. It names no supertype: the compiler plugin
gives it the interfaces to implement, one for the functions of the service and one for the
members of each [marker](resources-and-handles.md).

```kotlin
@ServerService(NotesService::class)
class NotesServerService(private val store: NoteStore) {

    override fun search(query: String, limit: Int): List<Note> = store.search(query, limit)

    // A suspend function of the service is a suspend function here
    override suspend fun sync(): Int = store.sync()

    // A flow function returns its flow, which Remex collects for the caller
    override fun changes(): Flow<Note> = store.changes

    // A property of the service is a property
    override var title: String
        get() = store.title
        set(value) {
            store.title = value
        }
}
```

Each function is marked `override`, so the compiler reports a function that is missing, or whose
parameters differ from the service. The class is a plain Kotlin class: its constructor takes what
it needs, like the `store` above, and the [server environment](environments.md) tells how to
build it for each connection.

A few declarations change shape on the server:

| In the service | In the server service |
|---|---|
| `fun search(query: String, limit: Int = 20)` | `fun search(query: String, limit: Int)`, without the default |
| `fun Notebook.add(title: String): Note` | `fun add(receiver: FileNotebook, title: String): Note` |
| `val Notebook.size: Int` | `fun size(receiver: FileNotebook): Int` |
| `var Settings.label: String` | `fun label(receiver: Settings): String` and `fun label(receiver: Settings, value: String)` |
| `fun open(name: String): Notebook` | `fun open(name: String): FileNotebook` |
| `fun each(action: (Note) -> Unit)` | The same, with a Kotlin lambda |

A member with a receiver takes it first, as a parameter named `receiver`. A marker becomes the
class that the server service binds it to, like `FileNotebook`.

## Where a function runs

Each run of a program, and each direct call, runs on one thread at a time. A function that is not
suspend runs on that thread, in the middle of its program:

- **A function that returns fast needs nothing.** A lookup in memory runs in place.
- **A suspend function chooses its own context**, like any suspend function. It may switch with
  `withContext`, and the program waits without holding a thread.
- **A function that blocks its thread is marked `@Blocking`**, as below. Otherwise it holds the
  thread of its program, and of the other tasks of that program.

## Blocking functions

`@Blocking` marks a function that blocks its thread, like a file read or a query of a database
driver that is not suspend. The server runs it on its blocking dispatcher, `Dispatchers.IO` by
default, so the other tasks of the program keep running meanwhile.

```kotlin
// Every function of the class blocks
@ServerService(NotesService::class)
@Blocking
class NotesServerService(private val store: NoteStore) {

    override fun search(query: String): List<Note> = store.search(query)

    // Interrupts the thread when its program is cancelled
    @Blocking(interruptible = true)
    override fun delete(id: Long) {
        store.delete(id)
    }

    // Suspends, so it is never blocking
    override suspend fun sync(): Int = store.sync()
}
```

On a class, the annotation covers all its functions. On a function, it wins over the one of its
class.

Cancelling a program waits until its blocking call returns, like `withContext`. With
`@Blocking(interruptible = true)`, it interrupts the thread of the call instead, like
`runInterruptible`.

## Sharing or extending a server service

A server service is a class like any other. It may be open, so that an application extends the
service of a library and adds its own checks, as [Services per
connection](../server/services-per-connection.md) shows. It also implements the functions that
turn the exceptions of the application into [faults](faults.md).

## Things to know

- **A suspend function, or one that returns a flow, is never `@Blocking`.** Both choose their own
  context, with `withContext` or `flowOn`, so the compiler plugin refuses the annotation on them.
- **Only the JVM and Android interrupt a blocking call.** Elsewhere `interruptible` changes
  nothing, and cancelling waits until the call returns.
- **JS and Wasm have one thread.** A `@Blocking` function runs in place there, and blocks every
  program of the server while it runs.
- **A function that is not `@Blocking` must not block.** A long computation or a blocking read
  written in a plain function freezes its program, and each program that waits for the same
  thread. Mark it `@Blocking`, or make it suspend.
- **The state of a server service is shared by the programs that call it.** One instance serves a
  whole session, and two invocations of that session run in parallel. Guard what they share, as
  in any server code.
