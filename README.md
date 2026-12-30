[remex_docs]: https://manriif.github.io/remex/docs/

# Remex

![Stability](https://img.shields.io/badge/stability-experimental-orange.svg)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-dokka-green)][remex_docs]
[![Maven Central](https://img.shields.io/maven-central/v/io.github.manriif.remex/remex-client?label=Maven%20Central&logo=apache-maven&color=teal)](https://central.sonatype.com/artifact/io.github.manriif.remex/remex-client)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.manriif.remex?label=Gradle%20Plugin%20Portal&logo=gradle&color=teal)](https://plugins.gradle.org/plugin/io.github.manriif.remex)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-purple.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)

![platform-jvm](https://img.shields.io/badge/platform-jvm-DB413D.svg?style=flat)
![platform-android](https://img.shields.io/badge/platform-android-6EDB8D.svg?style=flat)
![platform-android--native](https://img.shields.io/badge/platform-android%20native-6EDB8D.svg?style=flat)
![platform-js](https://img.shields.io/badge/platform-js-F8DB5D.svg?style=flat)
![platform-wasmjs](https://img.shields.io/badge/platform-wasm--js-624FE8.svg?style=flat)
![platform-wasmwasi](https://img.shields.io/badge/platform-wasm--wasi-624FE8.svg?style=flat)
![platform-linux](https://img.shields.io/badge/platform-linux-2D3F6C.svg?style=flat)
![platform-windows](https://img.shields.io/badge/platform-windows-4D76CD.svg?style=flat)
![platform-macos](https://img.shields.io/badge/platform-macos-111111.svg?style=flat)
![platform-ios](https://img.shields.io/badge/platform-ios-CDCDCD.svg?style=flat)
![platform-watchos](https://img.shields.io/badge/platform-watchos-C0C0C0.svg?style=flat)
![platform-tvos](https://img.shields.io/badge/platform-tvos-808080.svg?style=flat)

Remote execution for Kotlin Multiplatform: a client calls the functions of a server, or sends it a
program written in Kotlin that calls them all in one round trip.

```kotlin
// Runs on the server: one round trip deletes the drafts among the notes found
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

## Table of contents

- [Why Remex](#why-remex)
- [What it offers](#what-it-offers)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Project state](#project-state)
- [Modules](#modules)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

## Why Remex

Remex is a way to run code on the other side of a boundary: in a Web Worker, in another process
or on a server.

It was born from [Ksqlite](https://github.com/manriif/ksqlite). In a browser, SQLite runs in a
Web Worker, which a page reaches only through messages. A bridge of one message per call would
have kept only a part of SQLite there, since much of its API is made of calls that follow each
other, like the steps of a statement inside a transaction. Remex lets the page send the whole
sequence.

A client of Remex does not only call the functions of a server. It writes a program in Kotlin,
with loops, conditions and exceptions, and the server runs it next to its services. A loop over
a thousand results, or a chain of calls where each needs the answer of the one before, crosses
once. The server offers small functions, and each client composes the sequence that it needs
from them, with no new function on the server.

The boundary is not written by hand. A service is a Kotlin interface in common code, from which
the compiler plugin generates the API of the client and the interfaces that the server
implements. The same service is reached in the same process, in a worker or over a network,
since only the transport changes. An object that cannot cross, like a database connection, stays
on the server, where the calls and the programs of its client reach it.

## What it offers

| | Module | What it is |
|---|---|---|
| `@Service` | `remex-annotations` | An interface whose functions a server offers |
| `@ServerService`, `@ServerEnvironment` | `remex-annotations` | The implementation of a service, and the services that a server offers |
| `@ClientService`, `@ClientEnvironment` | `remex-annotations` | The client side of a service, and the services that a client calls |
| `RemexServer` | `remex-server` | A server that runs the programs of its clients against its services |
| `RemexClient` | `remex-client` | A client that calls the functions of its server, and runs programs on it |
| The program DSL | `remex-client` | The Kotlin code of a program, which the client sends as bytecode |
| `MemoryTransport` | `remex-transport-memory` | A client and a server in the same process |
| `WorkerClientTransport`, `WorkerServerTransport` | `remex-transport-worker` | A page and the server that its Web Worker runs. [Koworker](https://github.com/manriif/koworker) builds the script of the worker |
| `KtorClientTransport`, `KtorServerTransport` | `remex-transport-ktor-client`, `remex-transport-ktor-server` | A client and a server over WebSockets, with Ktor |

- **One round trip for a whole program.** A program loops, branches, calls the functions of several
  services and catches their exceptions, all on the server. The client receives its result, or the
  flow that it returns.
- **Declared once, in common code.** A service is a Kotlin interface of functions and properties,
  and its models are Kotlin classes. The compiler plugin checks them, then generates the client API
  and the interfaces that the server implements.
- **Kotlin values across the boundary.** Builtin types, nullable types, lists, sets, maps, pairs,
  classes, sealed hierarchies, enums and generic classes cross as they are. A value type like
  `Duration` crosses through a composite, which maps it to builtin values.
- **Flows both ways.** A function returns a `Flow`, takes one from the client, or emits into a
  collector of the client. A flow runs ahead of its collection by a window of elements, and no
  further.
- **Exceptions that cross.** A service declares the faults that it raises. A program catches them by
  type, and the client gets them back as Kotlin exceptions, with the place in the program where it
  failed.
- **Objects that stay on the server.** A resource, like a connection, stays on the server while a
  client holds it, and closes once nothing reaches it. A handle stands for an object that the server
  owns, which never leaves it.
- **Lambdas and callbacks.** A server function takes a lambda that the program writes, and calls it
  on the server. A client callback is a lambda of the client, which the server calls back.
- **The standard library in programs.** Programs call the functions of Kotlin's strings,
  collections, maps, arrays, `Regex` and `Duration`, with capitalized names.
- **Concurrency in programs.** `Launch` and `Async` start tasks on the server, under the structured
  concurrency of their program, with `Mutex`, `Delay` and `WithTimeoutOrNull`.
- **Limits for clients that are not trusted.** A remote server counts the programs, the invocations,
  the instructions, the elements and the characters of each session, and stops what goes over.
- **Services that evolve.** A server matches the functions of a client by their signature, and the
  cases of its enums and sealed hierarchies and the fields of its models by name. It adds
  functions, faults, cases, fields and parameters with defaults without breaking older clients, and
  refuses a client that needs what it lacks.

### Supported platforms

The client, the server and the memory transport run on every target. The transports differ.

| Platform | Targets | Transports |
|---|---|---|
| JVM | `jvm` | Memory, Ktor |
| Android | `android` | Memory, Ktor |
| Apple | `macos`, `ios`, `tvos`, `watchos`, device and simulator | Memory, Ktor |
| Linux | `linuxX64`, `linuxArm64` | Memory, Ktor |
| Windows | `mingwX64` | Memory, Ktor |
| Android native | `androidNativeArm32`, `androidNativeArm64`, `androidNativeX86`, `androidNativeX64` | Memory, Ktor |
| JS and Wasm | `js`, `wasmJs` | Memory, Worker, Ktor |
| Wasm WASI | `wasmWasi` | Memory |

## Requirements

- Kotlin 2.5.0 or later.
- Java 17 or later, on the JVM.
- API 21 or later, on Android.
- IntelliJ IDEA 2026.3 or later, or Android Studio and IntelliJ IDEA 2026.2 with the registry flag
  that [Gradle plugin](docs/gradle-plugin.md#the-ide) gives.

## Getting started

Remex is on Maven Central. Its Gradle plugin is on the Gradle Plugin Portal too, where Gradle
looks for a plugin by default, so a build needs no plugin repository for it.

An application spreads Remex over up to three modules, which one module may also merge.

| Module | Holds | Needs |
|---|---|---|
| Shared | The services, their models and their faults | The plugin |
| Server | The implementations of the services, and the server | The plugin, `remex-server` and a transport |
| Client | The client side of the services, and the client | The plugin, `remex-client` and a transport |

```kotlin
// build.gradle.kts of the server module
plugins {
    id("io.github.manriif.remex") version "<version>"
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation("io.github.manriif.remex:remex-server:<version>")
            implementation("io.github.manriif.remex:remex-transport-memory:<version>")
        }
    }
}
```

The client module is the same with `remex-client`. The plugin adds `remex-stdlib` to each module:
the types and the exceptions that every service shares. [Gradle plugin](docs/gradle-plugin.md) tells
what else it does.

## Usage

**Read [Things to know](docs/things-to-know.md) first.** It lists the limits and the pitfalls of
Remex, and what differs between the platforms. [Concepts](docs/concepts.md) explains the ideas
behind the samples below, for a first contact with Remex.

### A service

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    fun search(query: String): List<Note>

    fun delete(id: Long)

    fun changes(): Flow<Note>
}

@Model
class Note(val id: Long, val title: String)
```

A service is written once, in the code that the client and the server share. Both find it by its
`id`. A `@Model` is a class whose values cross as the values of its fields.
[Services](docs/services.md) tells all that a service declares.

### Its server side

```kotlin
@ServerService(NotesService::class)
class NotesServerService(private val store: NoteStore) {

    override fun search(query: String): List<Note> = store.search(query)

    override fun delete(id: Long) {
        store.delete(id)
    }

    override fun changes(): Flow<Note> = store.changes
}

@ServerEnvironment(NotesServerService::class)
interface AppServerEnvironment
```

The compiler plugin gives `NotesServerService` the interface that it implements, hence the
`override`, and gives `AppServerEnvironment` a companion that creates the services of each
connection. [The server side](docs/services/server-side.md) tells how a service is implemented.

### Its client side

```kotlin
@ClientService(NotesService::class)
class NotesClientService

@ClientEnvironment(NotesClientService::class)
interface AppClientEnvironment
```

```kotlin
val transport = MemoryTransport()
val server = RemexServer.local(AppServerEnvironment { NotesServerService(store) }, transport)
val client = RemexClient(AppClientEnvironment(), transport)

// Each direct call is one round trip
val notes = client.search("kotlin")
client.delete(notes.first().id)

// The server collects the flow, and sends its elements as they come
client.changes().collect { note -> println(note.title) }
```

The compiler plugin generates `client.search` and the other direct calls from the client service.
`RemexServer.remote` serves clients that it does not trust, with limits.
[Server](docs/server.md) tells how to run both kinds.

### Programs

```kotlin
// Runs on the server: one round trip deletes the drafts among the notes found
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

// Installs the program on the server once, then sends only its input
val count = purge("kotlin")
```

A program holds references to the values of the server, never the values themselves, and calls
the functions of a service with capitalized names. `purge.call("kotlin")` returns a `Call`
instead, which follows the run and cancels it. [Programs](docs/programs.md) tells how to write
one.

### Going further

| To | Read |
|---|---|
| Send classes, sealed hierarchies, enums and generic classes | [Models](docs/services/models.md), [Sealed models and enums](docs/services/sealed-models-and-enums.md), [Generics](docs/services/generics.md) |
| Send a type of a library, like a `Duration` | [Composites](docs/services/composites.md) |
| Send and compute dates and times | [kotlinx-datetime](docs/libraries/kotlinx-datetime.md) |
| Raise errors that reach the client as Kotlin exceptions | [Faults](docs/services/faults.md) |
| Keep an object on the server, like a connection | [Resources and handles](docs/services/resources-and-handles.md) |
| Send values as they come, both ways | [Flows of a service](docs/services/flows.md), [Flows of a program](docs/programs/flows.md) |
| Let the server call code of the program, or of the client | [Lambdas](docs/services/lambdas.md), [Client callbacks](docs/services/client-callbacks.md) |
| Run several things at once in a program | [Tasks](docs/programs/tasks.md) |
| Serve clients that the server does not trust | [Limits](docs/server/limits.md), [Services per connection](docs/server/services-per-connection.md) |
| Reach a server in a Web Worker, or over a network | [Transports](docs/transports.md) |
| Change a service without breaking its clients | [Evolution](docs/services/evolution.md) |

## Project state

Remex is experimental. Its API, its bytecode and its protocol may change before version 1.0.

The tests run with `./gradlew build`, on the JVM, on Android on the host, on JS, on Wasm and on the
native targets of the machine. [Testing](docs/testing.md) tells what runs where.

## Modules

| Module | What it holds |
|---|---|
| [`remex-annotations`](remex-annotations/README.md) | The annotations that declare services, models, faults and environments |
| [`remex-core`](remex-core/README.md) | The references, models and adapters that clients and servers share |
| [`remex-stdlib`](remex-stdlib/README.md) | The Kotlin standard library as a service: its functions, its types and its exceptions |
| [`remex-client`](remex-client/README.md) | The client, its direct calls, and the program DSL |
| [`remex-server`](remex-server/README.md) | The server, which runs programs against its services |
| [`remex-transport-core`](remex-transport/core/README.md) | The API that every transport implements |
| [`remex-transport-memory`](remex-transport/memory/README.md) | The transport of a client and a server in the same process |
| [`remex-transport-worker`](remex-transport/worker/README.md) | The transport of a page and its Web Worker |
| [`remex-transport-ktor-client`](remex-transport/ktor/client/README.md) | The transport of a client, over the WebSockets of Ktor |
| [`remex-transport-ktor-server`](remex-transport/ktor/server/README.md) | The transport of a Ktor server |
| [`remex-transport-conformance`](remex-transport/conformance/README.md) | The tests that every transport passes, for the tests of a transport |
| [`remex-kotlinx-datetime-core`](remex-kotlinx/datetime/core/README.md) | The types of kotlinx-datetime as values of a service, and its functions for programs |
| [`remex-kotlinx-datetime-client`](remex-kotlinx/datetime/client/README.md) | The client side of the kotlinx-datetime service |
| [`remex-kotlinx-datetime-server`](remex-kotlinx/datetime/server/README.md) | The server side of the kotlinx-datetime service |
| [`remex-gradle-plugin`](remex-gradle-plugin/README.md) | The Gradle plugin, which applies the compiler plugin |
| [`remex-compiler-plugin`](remex-compiler-plugin/README.md) | The Kotlin compiler plugin, which checks services and compiles programs |
| [`remex-internal`](remex-internal/README.md) | The bytecode and the protocol that the client and the server share, internal to Remex |
| [`remex-utils`](remex-utils/README.md) | The utilities that the modules share, internal to Remex |
| [`remex-transport-ktor-internal`](remex-transport/ktor/internal/README.md) | The frames that both Ktor transports share, internal to Remex |

## Documentation

- [API reference][remex_docs], generated by Dokka
- [Concepts](docs/concepts.md): the ideas behind Remex, and where each piece of code runs
- [Things to know](docs/things-to-know.md): the limits and the pitfalls, and what differs between
  the platforms
- [Recommendations](docs/recommendations.md): how to shape a library of services, a service and a
  program
- [Services](docs/services.md): what a service declares, and how a client calls it
  - [The values that cross](docs/services/values.md), [Models](docs/services/models.md),
    [Sealed models and enums](docs/services/sealed-models-and-enums.md),
    [Generics](docs/services/generics.md), [Composites](docs/services/composites.md)
  - [Faults](docs/services/faults.md),
    [Resources and handles](docs/services/resources-and-handles.md),
    [Lambdas](docs/services/lambdas.md), [Client callbacks](docs/services/client-callbacks.md),
    [Flows](docs/services/flows.md), [Inline functions](docs/services/inline-functions.md)
  - [The server side](docs/services/server-side.md),
    [The client side](docs/services/client-side.md),
    [Environments](docs/services/environments.md), [Evolution](docs/services/evolution.md)
- [Programs](docs/programs.md): how to create a program and run it
  - [References](docs/programs/references.md), [Control flow](docs/programs/control-flow.md),
    [The standard library](docs/programs/standard-library.md),
    [Collections](docs/programs/collections.md), [Flows](docs/programs/flows.md),
    [Tasks](docs/programs/tasks.md), [Failures](docs/programs/failures.md)
- [Server](docs/server.md): how to run a server, local or remote
  - [Services per connection](docs/server/services-per-connection.md),
    [Limits](docs/server/limits.md), [The observer](docs/server/observer.md)
- [Transports](docs/transports.md): how a client reaches its server
  - [Worker](docs/transports/worker.md), [Ktor](docs/transports/ktor.md),
    [Writing a transport](docs/transports/writing-a-transport.md)
- [kotlinx-datetime](docs/libraries/kotlinx-datetime.md): the types and the functions of
  kotlinx-datetime in services and programs
- [Gradle plugin](docs/gradle-plugin.md): what the plugin adds to a build, its settings, and the
  IDE
- [Design](docs/design.md): how Remex is built, and why
- [Wire format](docs/advanced/wire-format.md): what each message holds, value by value
- [Testing](docs/testing.md): how Remex is verified

## Contributing

Open an issue before anything larger than a small fix. It is strongly recommended over a large
pull request: a feature of Remex spans its compiler plugin, its client and its server, which must
agree on every byte, so a change in one place often needs a change in the others.

[CONTRIBUTING.md](CONTRIBUTING.md) tells how to build the project, run its tests and change its
compiler plugin.

## License

Remex is licensed under the [MIT License](LICENSE).
