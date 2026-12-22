# Evolution

What a service may change while clients compiled against its older version still run, and what
breaks them. [Services](../services.md) tells how a service is declared, and [Server](../server.md)
how the handshake of a session goes.

A server and its clients are rarely rebuilt together. An application on a phone keeps the client
that it shipped with, while its server moves on. Remex lets a server add to its services without
breaking those clients, the way Kotlin lets a library add a function without breaking the code
compiled against it.

## Table of contents

- [The handshake](#the-handshake)
- [What a server may add](#what-a-server-may-add)
- [Functions](#functions)
- [Models](#models)
- [Cases](#cases)
- [Faults](#faults)
- [Breaking changes](#breaking-changes)
- [Things to know](#things-to-know)

## The handshake

A client and its server compare their services when a session opens, before the first call. The
client tells what it knows, and the server refuses a client that needs what it lacks. The refusal
reaches the client as an `IllegalStateException` that names what is missing.

| What | Matched by |
|---|---|
| Services | Their `id`, in any order |
| Functions | Their signature: receiver, name, types of the parameters and of the result |
| Faults | Their name and their fields, in any order |
| Entries of an enum, objects and cases of a sealed hierarchy | Their name |
| Fields of a model | Their name and their type |
| Composites | Their type, their mapper and what they map to |

Nothing is matched by position. So the order of the functions in a service, of the entries in an
enum or of the faults in a list does not matter.

## What a server may add

| A server adds | Older clients |
|---|---|
| A function, a property | Keep working |
| A last parameter with a default | Keep working: the server computes the default |
| A fault | Keep working: they get its nearest parent that they know |
| An entry, an object or a case | Keep working, until one of them receives the new one |
| A field with a default, to a model that clients send | Keep working: the server computes the default |
| A field, to a model that clients only receive | Keep working: the server does not send it |
| A service | Keep working |

Deploy servers first. A newer client is refused by an older server when it knows a function, a
fault, a field or a parameter that the server lacks, since the server could not read what it
sends.

## Functions

A function is found by its signature, without the names of its parameters. So renaming a
parameter breaks nothing, and changing a type makes another function.

A function also matches the signature that it had before its last parameters with defaults were
added. A client that does not send them gets their defaults:

```kotlin
// Version 1
fun search(query: String): List<Note>

// Version 2: clients of version 1 still call it, with a limit of 20
fun search(query: String, limit: Int = 20): List<Note>
```

A function that clients still use stays in the service, marked `@Deprecated` so that new code
avoids it. The deprecation follows the function to the client API.

## Models

The fields of a model match by name and type, the cases of a sealed model and the fields of a
fault included. A signature names the model without its fields, so adding a field keeps the
functions that use the model.

- **A client may lack fields.** The server does not send them, and fills those that it reads with
  their defaults.
- **A field that a client does not send needs a default.** A call that reads a field without one
  fails with an `IllegalArgumentException`. The server computes the defaults of the fields of
  every model and of every fault.
- **The fields that a client knows keep the order of the server.** A client that holds a field
  that the server lacks, or holds its fields in another order, is refused.

```kotlin
// Version 1
@Model
class Query(val text: String)

// Version 2: clients of version 1 send no limit, and the server reads 20
@Model
class Query(val text: String, val limit: Int = 20)
```

## Cases

The entries of an enum, the objects of a sealed hierarchy and the cases of a sealed model match
by name. Each side numbers them as it declares them, and the server translates each value that
crosses between the numbering of the client and its own.

A server may add a case. What only one side knows fails the call that carries it, like a Kotlin
`when` compiled against fewer cases fails on the new one:

- **A value of a case that the client does not know** fails the call with an
  `IllegalStateException`, like "Shape.Hexagon is not known to the client".
- **A value of a case that the server does not know** fails the call with an
  `IllegalArgumentException`.

A program never holds a case that its client lacks, since the call that would give it fails. So a
`When` that covers every case the client knows always finds its branch.

When older clients must read every value, do not send them a case that they lack. Map the type
with a [composite](composites.md) to a stable code, whose mapper reads an unknown code back as a
case of its own, like `Unknown`.

## Faults

Faults match by name and fields. A server may add a fault anywhere in the list, and may insert a
parent between a fault and its own parent.

An older client receives a fault that it does not know as its nearest parent that it knows, down
to a fault of the standard library. A fault that holds a value of a case unknown to the client
reaches it the same way, as its nearest parent that does not hold that value.

A service may gain a [dependency](environments.md#dependencies), whose faults its functions then
raise too. A client built before does not list that dependency, so it keeps receiving those
exceptions as faults of the standard library.

## Breaking changes

Some changes cannot keep older clients: removing a function that they call, changing the type of
a field, changing what a composite maps to. Such a change makes a new service, with a new `id`:

```kotlin
@Service(id = "app.Notes.v2")
interface NotesServiceV2
```

The server offers both services while its clients move, each with its own server service. The
two may share their code.

## Things to know

- **A newer client is refused by an older server**, when it knows something that the server
  lacks. The handshake names it. Deploy servers before clients, or keep a client from calling a
  new function until its server has it.
- **A field leaves a model only once no client holds it.** A client that knows a field that the
  server lacks is refused, whether it sends the field or reads it.
- **An older client fails on a case that it does not know**, when a call sends it one. The other
  calls keep working. [Cases](#cases) tells what to do when that cannot happen.
- **Incremental compilation may miss a change of a composite.** A module whose signatures depend
  on what a composite maps to is not recompiled when the mapper changes in another module, so the
  handshake refuses until both are rebuilt. Rebuild the modules of a service together after
  changing a composite.
