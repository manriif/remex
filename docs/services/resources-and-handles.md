# Resources and handles

The objects that stay on the server, like an open file or a registry: how a service names them,
how a client and its programs hold them, and when Remex closes them. [The values that
cross](values.md) lists what crosses as data instead.

Some objects cannot cross as data. An open notebook holds a file, and a library holds every
notebook of the server. A service names such an object with a marker, an interface that the shared
code sees without knowing the class behind it. The object stays on the server, and the other side
holds something that stands for it.

| | Resource | Handle |
|---|---|---|
| Stands for | An object that the server keeps for a client, like an open file | An object that the server owns, like a registry |
| Listed in | `resources` of the service | `handles` of the service |
| Bound by the server service with | `ResourceBinding` | `HandleBinding` |
| The class on the server | Implements `AutoCloseable`, or `SuspendCloseable` when its close suspends | Any class |
| A direct call returns | A `ResourceHandle` | Nothing: a handle never leaves the server |
| A model holds it as | `ResourceHandle<Marker>` | `ServerHandle<Marker>` |
| Closed by | Remex, once nothing holds it, or the client | Its owner, never Remex |

## Table of contents

- [Declaring the markers](#declaring-the-markers)
- [Binding them on the server](#binding-them-on-the-server)
  - [A close that suspends](#a-close-that-suspends)
- [Holding a resource](#holding-a-resource)
- [Holding a handle](#holding-a-handle)
- [A resource that is also a handle](#a-resource-that-is-also-a-handle)
- [Lifetime](#lifetime)
- [Things to know](#things-to-know)

## Declaring the markers

A marker is a plain interface. Its members are what a client may do with the object, declared in
the interface or as extensions in the body of the service.

```kotlin
// A resource: the server keeps one per client that opens it
interface Notebook {

    fun add(title: String): Note

    val size: Int
}

// A handle: the server owns it
interface Library {

    fun names(): List<String>
}

@Service(
    id = "app.Notes",
    resources = [Notebook::class],
    handles = [Library::class]
)
interface NotesService {

    fun open(name: String): Notebook

    fun library(): Library
}
```

The functions of the service name the markers as their parameters and their results, like any
type.

## Binding them on the server

The server service binds each marker to the class that the server keeps. Its functions then take
and return that class, not the marker:

```kotlin
class FileNotebook(val name: String) : AutoCloseable {

    val titles = mutableListOf<String>()

    fun add(title: String): Note = Note(titles.size + 1L, title).also { titles += title }

    override fun close() {
        titles.clear()
    }
}

@ServerService(
    NotesService::class,
    resources = [ResourceBinding(Notebook::class, FileNotebook::class)],
    handles = [HandleBinding(Library::class, FileLibrary::class)]
)
class NotesServerService(private val files: FileLibrary) {

    override fun open(name: String): FileNotebook = files.open(name)

    override fun library(): FileLibrary = files

    // The members of the markers take their object first, as `receiver`
    override fun add(receiver: FileNotebook, title: String): Note = receiver.add(title)

    override fun size(receiver: FileNotebook): Int = receiver.titles.size

    override fun names(receiver: FileLibrary): List<String> = receiver.notebooks.map { it.name }
}
```

`FileNotebook` does not implement `Notebook`. The marker only names it, and the server service
tells what each member does.

### A close that suspends

The class of a resource closes one of two ways. `FileNotebook` is an `AutoCloseable`, whose
`close()` returns once the resource is closed. A class that cannot close without suspending is a
`SuspendCloseable` of `remex.server` instead, like a notebook that stores its last titles on a
storage that answers later:

```kotlin
class StoredNotebook(private val storage: Storage) : SuspendCloseable {

    val titles = mutableListOf<String>()

    override suspend fun close() {
        // Remex waits until the storage holds every title
        storage.save(titles)
    }
}

@ServerService(
    NotesService::class,
    resources = [ResourceBinding(Notebook::class, StoredNotebook::class)],
    handles = [HandleBinding(Library::class, FileLibrary::class)]
)
class NotesServerService(private val files: FileLibrary)
```

The binding is written the same way, and nothing changes in the service or on the client. How a
class closes is a fact of one server, so two servers of the same service may differ. Remex calls
the suspending `close()` where it calls the other one, and waits until it returns.

A class implements one of the two, never both: their `close` differ only by `suspend`, which
Kotlin refuses. A class that implements neither is refused where the server service binds it.

## Holding a resource

A direct call that returns a resource gives the client a `ResourceHandle`. The client passes it
back to the members of the marker, and closes it when it is done:

```kotlin
val notebook: ResourceHandle<Notebook> = client.open("drafts")

val note = client.add(notebook, "Ideas")
val size = client.size(notebook)

notebook.close()
```

A program holds the resource itself, and calls its members on it:

```kotlin
// The notebook closes when the program ends
val added by client.programs.creating(String.adapter, Long.adapter) { title ->
    val notebook by Open(Literal("inbox"))

    notebook.Add(title).Id
}
```

A program hands a resource to its client in a model, whose field is a `ResourceHandle`:

```kotlin
@Model
class Opened(val notebook: ResourceHandle<Notebook>, val first: Note)

val opened by client.programs.creating(String.adapter, Opened) { name ->
    val notebook by Open(name)

    Opened(notebook, notebook.Add(Literal("First")))
}

// The notebook stays open: the client holds it now
val result: Opened = opened("ideas")
client.add(result.notebook, "Second")
result.notebook.close()
```

A program closes a resource before its end with `Close()`, which every resource has in programs.

## Holding a handle

A handle never leaves the server, so the client has no direct call for a function that takes or
returns one, nor for a member of its marker. Programs hold it between two calls:

```kotlin
val names by client.programs.creating(output = String.adapter) {
    val library by Library()

    library.Names().JoinToString(",")
}
```

A function passes a handle to another one inside a model, with a field typed
`ServerHandle<Library>`. Such a model fits functions only, as
[Models](models.md#where-a-model-may-go) tells.

## A resource that is also a handle

A resource marker may extend a handle marker, to share its members. The resource then has the
members of the handle, in direct calls and in programs. A program that passes it where the handle
is expected writes `AsHandle()`:

```kotlin
interface Titled {

    val name: String
}

interface Notebook : Titled

// In the service
fun describe(titled: Titled): String
```

```kotlin
// A direct call takes the handle of the resource
val notebook: ResourceHandle<Notebook> = client.open("drafts")
val name: String = client.name(notebook)
```

```kotlin
// A program reads the member on the resource
val notebook by Open(Literal("drafts"))

notebook.Name + Literal(" ") + Describe(notebook.AsHandle())
```

The class bound to `Notebook` then extends the class bound to `Titled`.

A member that the resource marker declares again wins over the inherited one, like an override.
When several of its handle markers declare the same member, the nearest one gives it: the marker
that the resource extends directly comes before the markers that this one extends.

`@ProgramOnly` follows the member. A member that the handle marker keeps for programs has no
direct call on the resource either, and a resource marker that is program-only inherits for
programs alone.

## Lifetime

A resource stays open while something holds it:

- **The invocation**, while it runs. When a program ends, the server closes the resources that
  the program opened and did not hand to its client.
- **The client**, through a `ResourceHandle` that a direct call or a program gave it, until it
  closes the handle.
- **The session**, which closes every resource of its client when it ends. So a client that
  crashes, or that forgets a handle, leaves nothing open.

A resource whose `close` throws stays held. Remex tries again whenever the session closes another
resource, until the session ends, and then tells the [observer](../server/observer.md) of the
server.

Who closes a resource itself also receives the failure of that close, like the failure of a call.
A client gets it from `close()` on its handle, and a program from `Close()`. A failure that a
service declares as a [fault](faults.md) arrives as that fault:

```kotlin
try {
    notebook.close()
} catch (failure: NoteLockedException) {
    // The notebook is still open on the server, which tries to close it again later
}
```

A `close()` whose connection ends before the server answers throws a `ConnectionClosedException`,
like a call in progress. The session still closes the resource on the server, but the client
cannot know whether that close succeeded. What the close was to store, like the end of a file, may
be missing.

## Things to know

- **The result of a program leaves once its resources are closed.** The server closes what the
  program opened and did not return before it replies. So the client finds them closed when its
  call returns, and a close that takes long delays the result. `close()` on a handle waits the
  same way: it suspends until the server closed the resource, at the cost of a round trip.
- **A suspending close is never cancelled.** A cancelled call, a lost connection or a server that
  closes still let it run to its end, since nothing would close the resource after a close that
  gave up. So a `close()` that never returns holds the end of its session. `RemexServer.close()`
  does not wait for these closes, and `join()` does.
- **A `close` may be called twice.** Remex tries again a close that threw, also after it gave the
  failure to who asked for the close. Write `close` so that a second call does no harm.
- **A handle of a lost connection is dead.** A `ResourceHandle` is valid while the connection that
  gave it lives. Once the session ended, the resource is closed, and a call that passes the handle
  fails with a `ConnectionClosedException`, like a call on the lost connection. So does `close()`
  on the handle. Open the resource again on the new connection.
- **A marker does not declare `close`.** Remex closes resources and gives each one its `Close()`
  in programs, so a member named `close` is refused.
- **Every marker of a service is bound.** A server service that leaves out the binding of a
  resource or of a handle does not compile. The markers of a
  [dependency](environments.md#dependencies) are bound by the server service of that dependency.
- **Two markers of a service cannot have the same name.** The server functions of each marker
  form an interface named like it.
- **A returned flow cannot hold a handle.** [Flows](../programs/flows.md#things-to-know) tells
  what to write instead.
- **A direct call only gives a resource as the receiver.** `client.describe(notebook)` does not
  exist, although `Notebook` extends `Titled`: `describe` takes the handle as a parameter, and a
  handle never leaves the server. Declare the function as a member of the handle marker, which
  the resource inherits, or call it from a program with `AsHandle()`.
- **An inherited member stays in its service.** A resource marker of one service that extends a
  handle marker of another service does not inherit its members, since each client service only
  knows its own markers. In a program, call the member on `AsHandle()`.
