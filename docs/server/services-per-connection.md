# Services per connection

How a server gives each client its own instance of a service, built from who connected, and
where it checks what that client may do. [Server](../server.md) tells how to create the server,
and [Environments](../services/environments.md#the-server-environment) how a server environment
takes its services.

A server environment takes one function per server service. The server calls it when a client
connects, and the session of that client uses the instance that it returns. The function receives
the metadata of the connection: what the transport knows of the client.

## Table of contents

- [The metadata](#the-metadata)
- [One service per user](#one-service-per-user)
- [Where rights are checked](#where-rights-are-checked)
- [Sharing an instance](#sharing-an-instance)
- [Things to know](#things-to-know)

## The metadata

The metadata is a value that the transport attaches to each connection. Its type is the type
parameter of the transport:

| Transport | Metadata |
|---|---|
| `MemoryTransport`, `WorkerServerTransport` | `Unit`: the client is the application itself |
| `KtorServerTransport<M>` | A value of `M` that the route gives, like the user that it authenticated |

With Ktor, the route decides who connected, then hands the socket to the transport:

```kotlin
// What the route knows of a client
class User(val name: String, val paid: Boolean)

val transport = KtorServerTransport<User>()

routing {
    webSocket("/remex") {
        // userOf is code of the application, which reads who the call comes from
        transport.serve(this, metadata = userOf(call))
    }
}
```

`userOf` stands for whatever identifies a caller in the application, like the principal that the
authentication of Ktor gave the call.

The server environment, the limits and the observer of the server all receive that `User`.

## One service per user

A service that must know its user takes it in its constructor, and the environment builds it from
the metadata:

```kotlin
// The service of a library, open so that an application extends it
@ServerService(NotesService::class)
open class NotesServerService {

    override fun open(name: String): String = name
}

// The service of the application, which checks what each user may do
class UserNotesServerService(private val user: User) : NotesServerService() {

    override fun open(name: String): String {
        check(user.paid) { "Opening $name needs a paid plan" }
        return super.open(name)
    }
}
```

```kotlin
val server = RemexServer.remote(
    environment = AppServerEnvironment { user -> UserNotesServerService(user) },
    transport = transport
)
```

Each connection gets its own `UserNotesServerService`. A client that is not allowed gets the
failure of the `check` as an `IllegalStateException`, with its message.

## Where rights are checked

A client may run any program against every function that its services offer, in any order and
with any argument. Remex does not know which calls are allowed. So the functions of the service
are the only place where rights are checked:

- **Check in each function** what its user may do, as `open` does above.
- **Check the arguments too**, like the identifier of a note that belongs to another user. A
  program passes whatever it wants.
- **Offer only what a client may reach.** A function that no client should call does not belong
  in a service that clients connect to.

The service never gets the connection itself. Only the session sends and receives over it.

## Sharing an instance

A function that returns the same instance each time shares it between all the connections:

```kotlin
val notes = NotesServerService()

val server = RemexServer.local(AppServerEnvironment { notes }, transport)
```

A server service whose class needs no argument has that function as its default. Such an instance
is called by several sessions at once, so it guards its own state.

## Things to know

- **A connection keeps the metadata that it opened with.** A Ktor connection that resumes over a
  new socket keeps its first metadata, and its services with it. The route still computes the
  metadata of the new socket, which the transport drops. So a change of rights reaches a client
  when it connects again, not when it resumes.
- **The state of a per-connection service ends with its connection.** What must outlive a
  connection, like a cache, goes in an object that the instances share.
- **An exception that no fault recognizes crosses with its message.** The `check` above reaches
  the client as an `IllegalStateException` with the text of the server. Do not put in a message
  what a client must not read.
