# Things to know

What can surprise a user of Remex, in one page: its limits, its pitfalls, and what differs
between the platforms. Each line gives the fact, and links to the guide that tells why and what
to do instead. [Concepts](concepts.md) explains how Remex works, which most of these follow from.

## Table of contents

- [Programs](#programs)
- [Values and models](#values-and-models)
- [Services](#services)
- [Flows](#flows)
- [Collections](#collections)
- [Lambdas and callbacks](#lambdas-and-callbacks)
- [Resources](#resources)
- [Server](#server)
- [Transports](#transports)
- [Libraries](#libraries)
- [Build and IDE](#build-and-ide)
- [Platforms](#platforms)

## Programs

- **`by` stores a value, `=` names an expression.** A size held with `=` counts the elements
  added after it. [References](programs/references.md#by-or-) tells what is read again.
- **A program is built at its first call.** A mistake that the compiler did not report shows
  then. [Failures](programs/failures.md#mistakes-in-a-body) lists both kinds.
- **A program created at each call ends up failing.** A client creates a bounded number of them.
  [Programs](programs.md#things-to-know) tells where to hold one.
- **Kotlin's `if` and `for` run on the client**, once, while the program is recorded.
  [Control flow](programs/control-flow.md#things-to-know) tells when that is wanted.
- **A `When` holds expressions only**, and an `If` gives a value only with its `Else`.
  [Control flow](programs/control-flow.md#things-to-know) has the details.
- **A `When` on an enum, a sealed type or a `Boolean` takes every value or an `Else`**, as a
  statement too, like Kotlin's. [Control
  flow](programs/control-flow.md#a-when-that-covers-every-value) tells which branches count.
- **`Echo` is read through a `Call` only**, and a `Call` is not cancelled with its caller.
  [Programs](programs.md#things-to-know) tells how each one behaves.
- **Tasks share one thread.** They pay off when they wait, not when they compute.
  [Tasks](programs/tasks.md#things-to-know) tells what holds them all.
- **A value to come is passed with its exact type.** A `DeferredReference` of a `Note` is not one
  of a `Note?`. [Tasks](programs/tasks.md#things-to-know) tells how to type its `Async`.
- **A release build records no source line**, so a failure there tells no place.
  [Failures](programs/failures.md#things-to-know) tells how to keep the lines.

## Values and models

- **Only what a service declares crosses.** A class without `@Model`, a star projection or a hot
  flow does not compile. [The values that cross](services/values.md#things-to-know) lists them.
- **A model has no subclass and does not hold itself.** Several shapes need a sealed model.
  [Models](services/models.md#things-to-know) tells the ways around.
- **A comparable model orders through a service that crosses it**, and a generic model or a case
  of a sealed model has no order. [Models](services/models.md#things-to-know) tells what to do
  instead.
- **A case of a sealed model is not a type of its own**, and an older client fails on a case that
  it does not know. [Sealed models and enums](services/sealed-models-and-enums.md#things-to-know)
  tells both.
- **Values of different cases name their sealed class**, like the branches of a `When`, the
  elements of a list or a `var` that takes several cases.
  [Sealed models and enums](services/sealed-models-and-enums.md#things-to-know) tells how.
- **The server does not know the type of a generic value.** It keeps it and gives it back.
  [Generics](services/generics.md#things-to-know) lists what generics cannot do.
- **A composite is seen only by the modules that list its service.**
  [Composites](services/composites.md#things-to-know) tells what a library must ship.
- **A fault is data, not an exception.** Both sides turn it into their own exception.
  [Faults](services/faults.md#things-to-know) tells what breaks that.

## Services

- **Some Kotlin declarations are refused in a service**, like two overloads that differ by
  nullability, or a default that reads the service.
  [Services](services.md#things-to-know) lists them.
- **Deploy servers before clients.** A server may add to a service, and refuses a client that
  knows more than it does. [Evolution](services/evolution.md#things-to-know) tells what may change.
- **A function that blocks is marked `@Blocking`.** Otherwise it holds its whole program.
  [The server side](services/server-side.md#things-to-know) tells what each platform does.
- **The client API appears after a build, not after an IDE sync.**
  [The client side](services/client-side.md#things-to-know) tells what to run.
- **The functions of a service show as never used in the IDE**, outside a library in explicit API
  mode. [Services](services.md#things-to-know) tells why, and what to suppress.
- **A library ships no environment.** The application lists the services that it uses.
  [Environments](services/environments.md#things-to-know) tells why.

## Flows

- **A flow that crosses runs ahead of its collection**, so the side effects of its producer come
  early. [Flows of a service](services/flows.md#things-to-know) tells by how much.
- **A collector of the client costs a round trip per element, until the client buffers it.**
  [Flows of a service](services/flows.md#things-to-know) tells how, and what changes then.
- **A returned flow starts over at each collection**, and holds no handle of the server.
  [Flows of a program](programs/flows.md#things-to-know) tells where to keep a state.

## Collections

- **A comparator written in the program sorts slower than keys**, and a returned set or map is
  converted whole at its first read. [Collections](programs/collections.md#things-to-know) lists
  what each operation costs.

## Lambdas and callbacks

- **A lambda of a program runs on the server, a callback on the client.** The first costs
  nothing more, the second a round trip per call.
  [Client callbacks](services/client-callbacks.md) compares them.
- **A lambda that the server keeps outlives its program**, without the tasks and the resources
  of that program. [Lambdas](services/lambdas.md#things-to-know) tells what it may still do.
- **A lambda that is not suspend cannot call a suspend function**, nor leave a loop around it.
  [Lambdas](services/lambdas.md#things-to-know) lists what a lambda takes and gives.
- **A callback works only while its function runs.**
  [Client callbacks](services/client-callbacks.md#things-to-know) tells what to return instead.

## Resources

- **A handle dies with its connection**, and a close that fails goes to who asked for it.
  [Resources and handles](services/resources-and-handles.md#things-to-know) tells when an object
  closes, and what a close that suspends or fails does.

## Server

- **A local server sets no limit, and no server restricts which functions a client calls.**
  [Server](server.md#things-to-know) tells where each check belongs.
- **The limits of a remote server count and estimate.** A session may hold more than its budget
  for a moment. [Limits](server/limits.md#things-to-know) tells by how much.
- **Remex limits neither connections nor sessions.** [Server](server.md#things-to-know) tells
  where to bound them.
- **A connection keeps the rights that it opened with**, even after it resumed.
  [Services per connection](server/services-per-connection.md#things-to-know) tells when a change
  takes effect.

## Transports

- **A byte array crosses the memory transport as the same array.**
  [Transports](transports.md#things-to-know) tells when to copy it.
- **A worker that stops without an error leaves its calls waiting.**
  [The worker transport](transports/worker.md#things-to-know) tells how to guard against it.
- **A Ktor connection resumes after a dropped socket, for a while.** Past that, the session and
  what it held are lost. [The Ktor transport](transports/ktor.md#things-to-know) tells the limits.
- **Ktor cannot carry half of a surrogate pair in a string.**
  [The Ktor transport](transports/ktor.md#things-to-know) tells what it becomes.

## Libraries

- **kotlinx-datetime runs on the server**, with its clock and its time zone, and a time zone
  crosses as its id. [kotlinx-datetime](libraries/kotlinx-datetime.md#things-to-know) tells what
  each side must know.

## Build and IDE

- **The compiler plugin is built for given versions of Kotlin**, and the IDE needs a setting to
  load it. [Gradle plugin](gradle-plugin.md#things-to-know) tells which.

## Platforms

- **JS and Wasm have one thread.** A blocking function runs in place there, and a callback of the
  client that is not suspend cannot be served. [The server
  side](services/server-side.md#things-to-know) and [Client
  callbacks](services/client-callbacks.md#things-to-know) tell what to declare instead.
- **A server on JS is the slowest**, and its regexes escape the limits.
  [Limits](server/limits.md#things-to-know) tells why a remote server avoids it.
- **`Double.ToString()` follows the platform of the server**, like Kotlin's.
  [The standard library](programs/standard-library.md#things-to-know) gives an example.
- **Only the JVM and Android interrupt a blocking call.**
  [The server side](services/server-side.md#things-to-know) tells what the others do.
- **The transports do not all run everywhere.** The worker transport needs a browser, and Ktor
  has no `wasmWasi`. [Transports](transports.md#choosing-a-transport) has the table.
