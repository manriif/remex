# Concepts

The ideas behind Remex, for someone who has never used it: what a service, a server, a client and a
program are, and where each piece of code runs. The [README](../README.md#getting-started) shows
the setup. [Services](services.md), [Programs](programs.md), [Server](server.md) and
[Transports](transports.md) develop each idea.

## Table of contents

- [A boundary and its round trips](#a-boundary-and-its-round-trips)
- [The three pieces of code](#the-three-pieces-of-code)
- [Direct calls](#direct-calls)
- [Programs](#programs)
- [Values and adapters](#values-and-adapters)
- [What stays on the server](#what-stays-on-the-server)
- [Sessions](#sessions)
- [Trust](#trust)
- [Where to go next](#where-to-go-next)

## A boundary and its round trips

A client and a server sit on the two sides of a boundary: a Web Worker, another process or a
network. Crossing it takes a message, and the answer takes another one. The two together are a
round trip.

Calling the functions of the server one at a time costs a round trip per call. Deleting the drafts
among the notes of a search takes one call to find them, then one call per draft:

```kotlin
// One round trip
val notes = client.search("kotlin")

for (note in notes) {
    if (note.title.startsWith("Draft")) {
        // One round trip per draft
        client.delete(note.id)
    }
}
```

Remex lets the client send the whole loop instead. The server runs it next to its functions, and
answers once:

```kotlin
// One round trip, whatever the number of drafts
val purge by client.programs.creating(String.adapter, Int.adapter) { query ->
    var deleted by 0

    For(Search(query)) { _, note ->
        If(note.Title.StartsWith("Draft")) {
            Delete(note.Id)
            deleted += Literal(1)
        }
    }

    deleted
}

val count = purge("kotlin")
```

Both forms call the same two functions of the server. The first one is made of direct calls, and
the second one is a program.

## The three pieces of code

An application writes three pieces of Kotlin code. The compiler plugin of Remex completes each one
when its module compiles.

| Piece | Lives in | The application writes | The compiler plugin adds |
|---|---|---|---|
| The service | The code that both sides share | An interface marked `@Service`, with its models and its faults | The adapter and the reference of each model, which let it cross |
| The server side | The server | A class marked `@ServerService`, and an interface marked `@ServerEnvironment` | The interface that the class implements, and the function that creates the environment |
| The client side | The client | A class marked `@ClientService`, and an interface marked `@ClientEnvironment` | The direct calls, the functions of programs, and the function that creates the environment |

The service tells what the server offers, without telling how:

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    fun search(query: String): List<Note>

    fun delete(id: Long)
}

@Model
class Note(val id: Long, val title: String)
```

The server side tells how:

```kotlin
@ServerService(NotesService::class)
class NotesServerService(private val store: NoteStore) {

    override fun search(query: String): List<Note> = store.search(query)

    override fun delete(id: Long) {
        store.delete(id)
    }
}
```

`NotesServerService` names no supertype, and its functions are still marked `override`. The compiler
plugin gives the class the interface that it implements, so a function that is missing or misspelled
does not compile.

The client side is often an empty class:

```kotlin
@ClientService(NotesService::class)
class NotesClientService
```

It is where the plugin attaches what the client calls: `client.search("kotlin")` for a direct call,
and `Search(query)` for a program. An environment then lists the services of an application, one
for the server and one for the client. [Services](services.md) tells all that a service declares.

The IDE shows the generated code once it runs the compiler plugin, and the functions of the client
once the module was built. [Gradle plugin](gradle-plugin.md#the-ide) tells what each one needs.

## Direct calls

A direct call runs one function of the service on the server, in one round trip. It is a suspend
function of the client that has the name and the parameters of the function of the service:

```kotlin
val notes: List<Note> = client.search("kotlin")
```

Its arguments cross to the server as values, and its result crosses back the same way. So the
`notes` above are copies, which the client reads and changes without reaching the server again.

A direct call fits one function. A sequence of calls, a loop, or a call that depends on the result
of another one fits a program.

## Programs

A program is Kotlin code that the client writes and that the server runs.

Its body is a lambda. Running the lambda does not run the program: it records each statement, and
the client turns that record into bytecode, a compact list of instructions. The server reads the
bytecode and runs it. Four things follow, which explain how a program looks:

- **A program holds references, never values.** While the lambda records, the server has computed
  nothing yet. So `Search(query)` gives a reference, a name for the list that the server will hold
  when the program runs. `note.Title` is another reference, and `query` too.
- **What runs on the server is capitalized.** `If`, `For`, `Search` and `Title` are the recorded
  forms of `if`, `for`, `search` and `title`. The capital letter tells at a glance what the server
  runs.
- **Kotlin's own statements run on the client.** A Kotlin `if` or `for` in a body runs while the
  lambda records, once, before anything reaches the server. It decides what the program holds, and
  cannot read a reference, whose value does not exist yet.
- **A program is built once and runs many times.** `purge("kotlin")` and `purge("draft")` run the
  same bytecode with another input. The server keeps the programs of a client, so the later runs
  send the input alone.

```kotlin
val verbose = true

val purge by client.programs.creating(String.adapter, Int.adapter) { query ->
    var deleted by 0

    For(Search(query)) { _, note ->
        Delete(note.Id)
        deleted += Literal(1)

        // A Kotlin `if`: decided on the client, when the program is recorded
        if (verbose) {
            // Recorded only when `verbose` is true, then run by the server at each turn
            Echo(note.Title)
        }
    }

    deleted
}
```

A program calls the functions of its services, the functions of Kotlin's standard library that
Remex offers, and the statements of the program DSL. It cannot call any other Kotlin function on a
reference, like `println(note.Title)`, since that function would run on the client, while the
lambda records. [Programs](programs.md) tells how to write one.

## Values and adapters

What crosses the boundary is data: numbers, strings, collections, and the classes that a service
marks as models. [The values that cross](services/values.md) lists them.

An adapter tells Remex how a type crosses. `Int.adapter` is the adapter of `Int`, and the companion
of a model is the adapter of that model, so `Note` alone names the adapter of `Note`. A program
names the adapters of its input and of its output, as in `creating(String.adapter, Int.adapter)`. A
direct call needs none, since the compiler plugin reads the types of its function.

## What stays on the server

Some objects cannot cross as data, like an open file or a database connection. A service names
them with an interface, and the object stays on the server. The client and its programs hold a
handle that stands for it, and Remex closes the object once nothing holds it.
[Resources and handles](services/resources-and-handles.md) tells how.

A program also passes lambdas to the functions of the server. Such a lambda is part of the program,
so it runs on the server too, without a round trip. [Lambdas](services/lambdas.md) shows them.

## Sessions

A client connects when it makes its first call, not when it is created. The connection opens a
session on the server, which starts with a handshake: both sides compare the services that they
know, and the server refuses a client that needs what it lacks.

The session then holds what belongs to its client: the programs that the client installed, and the
objects of the server that the client holds. When the client closes, or when its connection ends,
the session ends and closes those objects. So a client that crashes leaves nothing open.

## Trust

A program is code that the client chooses. Whether a server runs it freely depends on who the
client is:

- **`RemexServer.local`** serves the clients of its own application, in the same process or in its
  Web Worker. It trusts them, and sets no limit.
- **`RemexServer.remote`** serves clients that it does not know, like over a network. It counts
  what each program takes, and stops the one that goes over.

Neither restricts which functions a client calls: a client may call every function of the services
of its connection, in any order. A service that must check what a user may do checks it in its own
functions. [Server](server.md) tells how to run both kinds.

## Where to go next

| To | Read |
|---|---|
| Declare what a server offers | [Services](services.md) |
| Write the code that runs on the server | [Programs](programs.md) |
| Run a server, and set its limits | [Server](server.md) |
| Connect a client to its server | [Transports](transports.md) |
| Set up the build and the IDE | [Gradle plugin](gradle-plugin.md) |
| Know the limits before choosing Remex | [Things to know](things-to-know.md) |
| Shape a library, a service or a program | [Recommendations](recommendations.md) |
| See how Remex is built | [Design](design.md) |
