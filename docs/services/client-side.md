# The client side

What a client gets from a service: the class marked `@ClientService`, and the functions that the
compiler plugin generates from it. [Services](../services.md) tells how the service is declared,
and [Gradle plugin](../gradle-plugin.md#the-client-api) when the generated code is written.

## The client service

A class marked `@ClientService` is the client side of a service. For most services it is empty:

```kotlin
@ClientService(NotesService::class)
class NotesClientService
```

A client module writes it once, for all the applications that use the service. It is the anchor
of the client API: the compiler plugin generates that API in its package, and a
[client environment](environments.md) lists it to give a client the service.

The class implements what runs on the client:

- **The [inline functions](inline-functions.md)** of the service, written with the program DSL.
- **The functions of its [faults](faults.md)**, which turn each fault into a Kotlin exception.

Its constructor may take arguments, which these implementations read. The client environment
then takes the instance.

## The generated API

Remex generates two files per client service, as Kotlin sources that the IDE completes and
imports:

| File | Package | Holds | Example |
|---|---|---|---|
| `NotesClientServiceApi.kt` | The package of the client service | The direct calls | `client.search("kotlin")` |
| `NotesClientServiceDsl.kt` | The `dsl` package below it | The functions of programs | `Search(query)` |

A direct call is a suspend extension of the client. It has the name and the parameters of its
function, takes Kotlin values and returns one. The direct call of a function that returns a flow
is not suspend: it returns the flow, which calls the server when it is collected.

A program function has the capitalized name of its function. It takes references and returns
one, and is only visible inside a program. The `dsl` package also holds what programs need for
the types of the service:

- **The `Literal`, the `When` and the `Null`** of each [composite](composites.md) and of each
  [sealed hierarchy of objects](sealed-models-and-enums.md#sealed-hierarchies-of-objects).
- **The names of the faults**, which `Catch` and `Throw` take.

Both files keep the KDoc of the service, so the documentation of a function follows it to the
client.

## What has no direct call

Some members are called by programs only:

| Member | Why |
|---|---|
| A member marked `@ProgramOnly` | The service asks for it |
| A function that takes a [lambda](lambdas.md) | A lambda of a program needs a program |
| A function that takes or returns a [handle](resources-and-handles.md) | A handle never leaves the server |
| An [inline function](inline-functions.md) | Its body is program DSL |

The member of a handle marker is the exception: it has a direct call on each resource that
inherits it, as [Resources and handles](resources-and-handles.md#a-resource-that-is-also-a-handle)
tells.

## Things to know

- **The client API comes from a Gradle task, not from an IDE sync.** A build writes it, or the
  task of its source set, like `generateCommonMainRemexApi`. Until then the IDE shows
  `client.search` as unresolved. [Gradle plugin](../gradle-plugin.md#the-client-api) tells why.
- **A client service may compile only once the task ran.** The task also writes the adapters of
  the functions whose input or output is not one plain type, which the client service refers to.
  A build runs the task before it compiles, so only the IDE shows the gap.
- **A library ships its client service, not its client environment.** The application lists the
  client services that it uses, as [Environments](environments.md#libraries) tells.
- **Two client services of one service clash.** An environment takes one implementation per
  service, so list a single client service for each.
