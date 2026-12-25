# Services

What a service declares, and how a client calls it. [Concepts](concepts.md) tells what a service is
for, the guides listed [below](#guides) develop each thing that it declares, and
[Programs](programs.md) tells how a program calls it.

## Table of contents

- [A first service](#a-first-service)
- [Calling it](#calling-it)
- [Annotations](#annotations)
- [Guides](#guides)
- [Things to know](#things-to-know)

## A first service

A service is an interface marked with `@Service`. The functions and the properties of its body are
what the server offers, declared as in Kotlin.

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    // Called directly, or from programs
    fun search(query: String, limit: Int = 20): List<Note>

    // Waits without holding a thread of the server
    suspend fun sync(): Int

    // Returns the flow whose elements the server sends
    fun changes(): Flow<Note>

    // Read and set like a Kotlin property in programs
    var title: String
}

@Model
class Note(val id: Long, val title: String)
```

- **The `id` names the service on both sides.** A client and a server find a service by its `id`.
  Two services never share one, and changing the id makes another service. Renaming the interface
  keeps it.
- **Only the body counts.** A member that the interface inherits is not part of the service, so
  the compiler plugin reports an inherited member that is abstract. A service builds on another one
  through its [dependencies](services/environments.md#dependencies).
- **A function may be `suspend`.** The server then implements it with a suspend function. A
  function that is not suspend runs on the thread of its program, unless it is
  [blocking](services/server-side.md#blocking-functions).
- **A parameter takes a default value**, written as in Kotlin. A direct call computes it on the
  client. A program leaves the parameter out, and the server computes it.

## Calling it

A client calls a member of a service in two ways. A direct call is a suspend function of the
client, which takes one round trip. A program calls the member with a capitalized name, among its
other statements.

| Declaration | Direct call | In a program |
|---|---|---|
| `fun search(query: String): List<Note>` | `client.search("kotlin")` | `Search(query)` |
| `val count: Int` | `client.count()` | `Count` |
| `var title: String` | `client.title()`, `client.setTitle("Ideas")` | `Title`, `Title = text` |
| `fun Notebook.add(title: String): Note` | `client.add(notebook, "Ideas")` | `notebook.Add(title)` |
| `val Notebook.size: Int` | `client.size(notebook)` | `notebook.Size` |
| `fun Duration.Companion.ofDays(days: Int): Duration` | `context(client) { Duration.ofDays(2) }` | `Duration.OfDays(days)` |
| `operator fun Status.plus(other: Status): Status` | `client.plus(status, other)` | `status + other` |

A member with a receiver is called on that receiver in a program, like an extension. Its direct
call takes the receiver first, as a parameter named `receiver`. A function of an object, like a
companion, takes the client as its context, hence the `context(client)`.

`@ProgramOnly` leaves out the direct call of a function or a property. On a service or a marker, it
leaves out those of all their members. It fits a member that is only useful between two other
calls, like a function that takes an object of the server.

```kotlin
// Programs call Touch(id). The client has no touch function.
@ProgramOnly
fun touch(id: Long)
```

The client API is generated code: the direct calls come in the package of the client service, and
the functions of programs in the `dsl` package below it. [The client
side](services/client-side.md) tells where it comes from.

## Annotations

| Annotation | Goes on | What it declares | Guide |
|---|---|---|---|
| `@Service` | An interface | The functions and the properties that a server offers | This document |
| `@Model` | A class | A class whose values cross as the values of its fields | [Models](services/models.md) |
| `@Defaulted` | A model | A model whose fields with a default a program may leave out | [Models](services/models.md#defaults) |
| `@Composite` | The `composites` of a service | A value type that crosses through a mapper | [Composites](services/composites.md) |
| `@Fault` | A class | An error that crosses | [Faults](services/faults.md) |
| `@ServerService` | A class | The implementation of a service | [The server side](services/server-side.md) |
| `@Blocking` | A server service or one of its functions | A function that blocks its thread | [The server side](services/server-side.md#blocking-functions) |
| `@ClientService` | A class | The client side of a service | [The client side](services/client-side.md) |
| `@ServerEnvironment`, `@ClientEnvironment` | An interface | The services that an application offers or calls | [Environments](services/environments.md) |
| `@Inline` | A function of a service | A function that the client writes with the program DSL | [Inline functions](services/inline-functions.md) |
| `@ProgramOnly` | A member, a marker or a service | A member that only programs call | This document |
| `@ClientCallback` | A parameter of a function | A lambda of the client, which the server calls back | [Client callbacks](services/client-callbacks.md) |

## Guides

| Guide | What it tells |
|---|---|
| [The values that cross](services/values.md) | The types that a function takes and returns |
| [Models](services/models.md) | The classes that cross as their fields, their defaults, and where each one may go |
| [Sealed models and enums](services/sealed-models-and-enums.md) | The types that have several cases |
| [Generics](services/generics.md) | Generic models and generic functions |
| [Composites](services/composites.md) | The value types that cross through a mapper, like `Duration` |
| [Faults](services/faults.md) | The errors that cross, and the Kotlin exceptions that they become |
| [Resources and handles](services/resources-and-handles.md) | The objects that stay on the server |
| [Lambdas](services/lambdas.md) | The lambdas that a program passes to a function |
| [Client callbacks](services/client-callbacks.md) | The lambdas of the client that the server calls back |
| [Flows](services/flows.md) | The functions that return, take or feed a flow |
| [Inline functions](services/inline-functions.md) | The functions that the client writes out of other ones |
| [The server side](services/server-side.md) | How a server implements a service |
| [The client side](services/client-side.md) | What a client gets from a service |
| [Environments](services/environments.md) | How an application lists its services, and how a service uses another one |
| [Evolution](services/evolution.md) | What a service may change without breaking its clients |

## Things to know

- **A default value cannot read the service, nor a resource or a handle.** A default runs on the
  side that leaves its parameter out: the client for a direct call, the server for a program.
  Neither side holds the service as it is declared, so `fun Notebook.read(count: Int = size)` does
  not compile. Make the parameter nullable with `null` as its default, and let the server compute
  the value, like `fun Notebook.read(count: Int? = null)` served by `count ?: receiver.size`. A
  parameter that is nullable already, and whose `null` means something else, needs a separate
  function. A parameter that is itself a resource or a handle takes no default.
- **Overloads that differ only by nullability are refused.** `fun bind(value: String)` beside `fun
  bind(value: String?)` would clash on the JVM, in the server functions and in the direct calls.
  Declare the nullable one alone, since a `String` is a `String?`. A primitive is boxed when
  nullable, so `bindInt(value: Int?)` beside `bindInt(value: Int)` is allowed.
- **A function cannot have a parameter named `receiver`.** The direct calls and the server
  functions give that name to the receiver of an extension. For the same reason, two functions of
  the same name cannot take the same parameters once the receiver comes first.
- **A `vararg` takes the references of its elements in a program**, like `Joined(separator,
  Literal("a"), Literal("b"))`, or an array that the program holds, where Kotlin spreads an array
  with `*`. A direct call takes Kotlin values as usual. An empty `vararg` of values that are not
  builtins has no type of elements, so an inline function that iterates it fails when the client
  builds the program.
- **A function of an object that has a member of the same name is called by programs only.** The
  member would shadow the direct call, as for `Clock.System.now`. The program function is
  capitalized, so nothing shadows it.
- **Mirroring a member of a Kotlin type warns that it is shadowed.** A service that declares
  `operator fun UByte.plus` gets the warning `EXTENSION_SHADOWED_BY_MEMBER`, since `UByte` has a
  `plus` already. Suppress it in the file of the service. The server is not affected, since it
  takes the receiver as a parameter.
- **The IDE marks the functions of a service as never used.** Only the code that the compiler
  plugin generates calls them, and the IDE looks for a call in the sources. A property of a model
  that only programs read is marked the same way. Put `@Suppress("unused")` on the service or the
  model, or `@file:Suppress("unused")` in their file. A library in explicit API mode is spared,
  since the IDE leaves its public declarations out.
- **Only `@Deprecated` and the opt-in markers follow a member to the client API.** The generated
  functions copy the deprecation and every `@RequiresOptIn` marker of their member, of its marker,
  of the service and of the types that they pass. `@JvmName`, `@Throws`, `@JsName` and `@ObjCName`
  would break or mislead there, so they are not copied.
