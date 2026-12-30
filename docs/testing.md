# Testing

How Remex is verified. [CONTRIBUTING.md](../CONTRIBUTING.md#building) tells how to run the tests.

## Table of contents

- [What a build runs](#what-a-build-runs)
- [Suites](#suites)
  - [The compiler plugin](#the-compiler-plugin)
  - [The integration tests](#the-integration-tests)
  - [The transports](#the-transports)
  - [The other modules](#the-other-modules)
- [Special checks](#special-checks)

## What a build runs

`./gradlew build` compiles every target, checks the public API of the published modules against its
record, and runs the tests of the targets that the machine can run:

| Target | Task | Transport of the integration tests |
|---|---|---|
| JVM | `jvmTest` | Memory |
| JVM | `jvmKtorTest` | Ktor, over its test engine |
| Android, on the host | `testAndroidHostTest` | Memory |
| JS and Wasm | `jsNodeTest`, `jsBrowserTest`, `wasmJsNodeTest`, `wasmJsBrowserTest` | Memory |
| Wasm WASI | `wasmWasiTest` | Memory |
| Native | The target of the machine, like `macosArm64Test`, and its simulators on macOS | Memory |

`jvmKtorTest` runs the classes of `jvmTest` again, with the system property `remex.transport` set to
`ktor`, so every integration test also runs between a Ktor client and a Ktor server.

## Suites

### The compiler plugin

`remex-compiler-tests` runs the compiler plugin through the test framework of the Kotlin compiler,
on the JVM. Its tests are generated from the files of `testData`, one test per file, and each one
loads the jar that the DevKit builds.

| Suite | Data | What it checks |
|---|---|---|
| Diagnostics | `testData/diagnostics` | The errors and the warnings of the checkers, on services, models, faults and programs, marked in the source of each file |
| IR | `testData/ir` | The code that the plugin generates, dumped as IR and as Kotlin, against the dumps of the folder |
| Shared module | `testData/shared` | The same dumps for a module that declares services and models with neither the client nor the server on its classpath, so what the plugin generates there reaches neither |
| Client API | `testData/api` | The client API that the generate mode writes, against the expected sources |
| Source positions | `testData/positions` | The source lines that programs record for their stack traces |

### The Gradle plugin

The modules of `remex-gradle-tests` apply the Gradle plugin as a project does. Each one declares a
service, and its test calls it through the generated API:

| Module | Targets | What it checks |
|---|---|---|
| `remex-gradle-tests-jvm` | JVM | A project with the Kotlin JVM plugin alone: the API of its `main` source set, called from its tests |
| `remex-gradle-tests-generated` | JS, Wasm | A source directory that another task writes, like the one of a code generator: the API task runs after it, and the service uses what it declares |

The builds that the plugin stops, a Kotlin that is too old or a library of another version, have no
test, since a module of this build cannot fail it.

### The integration tests

`remex-integration-tests` runs a client and a server against each other, through the public API, on
every target. Each package holds a domain: its services, their two sides, and the programs and the
direct calls that use them.

| Package | What it checks |
|---|---|
| `collection`, `stdlib` | Lists, sets, maps and arrays in services and programs, and the functions of the stdlib |
| `composite`, `enumeration`, `objects` | Composites, enums and sealed hierarchies of objects, with their operators and their order |
| `sealed`, `generic`, `nullable`, `property` | Sealed models, generic models and functions, nullable values and defaults, properties |
| `ordering` | Models that implement `Comparable`: their comparisons in programs, and their place as keys of sorts, maxima, minima and comparators |
| `database`, `closing` | Resources and handles, in models, collections and flows, their lifetime, the resources that close by suspending, and those that refuse to close |
| `stream`, `hook` | Flows both ways, returned flows, buffers, failures of flows, and the flows that resources and handles produce |
| `lambda` | Server lambdas, lambdas kept as events, and client callbacks |
| `payment` | Faults: their tree, their catching, and older versions of a service on either side |
| `evolution` | Older and newer versions of a service: cases of enums and sealed hierarchies, fields of models and parameters with defaults that only one side knows |
| `dependency`, `plan` | Services that depend on others, services per connection, and the observer |
| `handshake`, `session` | What the handshake refuses and how it tells, and the sessions that a lost connection or an early stop ends |

Beside the packages:

| Suite | What it checks |
|---|---|
| `RemexTest` | A program that uses most of the DSL at once |
| `InterpreterTest` | The semantics of Kotlin that the interpreter follows, like a lambda that gives `Unit` |
| `InstallTest` | A program crosses once per server: the first session of a server sends its binary with its install, a later one its hash, and one whose program the server misses sends the binary once asked |
| `LimitsTest` | An invocation over a limit fails with an exception that names it, and its session goes on |
| `RoundTripTest` | Direct calls, a service that the server does not offer, and programs run from a coroutine |
| `StackTraceTest`, `ListingTest` | The source lines of a failure, and the listing of a program under its lines |
| `StandardTest` | The functions of the stdlib that programs call, run on the server |
| `WireTest` | On the JVM, the messages that a client sends and reads for a value of each kind, a flow, a collector, a callback and a failure, as [Wire format](advanced/wire-format.md) lists them |

### The transports

| Suite | Module | Targets | What it checks |
|---|---|---|---|
| `TransportConformance` | `remex-transport-conformance` | Each transport | The contract of a transport: every value crosses as written, messages stay in order, a message whose writer fails is not sent, and closing from either side, or the transport, fails `send` and `receive` |
| `MemoryTransportTest` | `remex-transport-memory` | All | The conformance suite on the memory transport |
| `WorkerTransportTest` | `remex-transport-worker` | JS, Wasm | The conformance suite on the worker transport, the strings, byte arrays and numbers that a message packs, the messages of one turn that leave together, and the closing of a page |
| `WorkerScriptTest` | `remex-transport-worker` | JS, Wasm, in a browser | A worker that `WorkerClientTransport` starts from a script, classic or module: the values of a message cross to its thread and back. A script that does not load closes the transport |
| `FrameMessagesTest` | `remex-transport-ktor-internal` | All | The encoding of the values, of a message with its count and of a batch, both ways, and the frames that are refused |
| `KtorTransportTest` | `remex-transport-ktor-server` | JVM | The conformance suite on the Ktor transport. A dropped socket loses no message, both ways, in order and once, and the connection keeps its metadata. Messages sent at once cross in frames that the other side takes, in the order of their sender. A request that suspends opens no socket meanwhile, and runs again for the socket that resumes |

### The other modules

| Suite | Module | What it checks |
|---|---|---|
| `BytecodeTest` | `remex-internal` | Each instruction and the binary cross their codec unchanged, and a binary cut anywhere decodes up to the cut or fails as invalid |
| `ContainersTest` | `remex-internal` | A size that no message holds fails at its first missing item, instead of allocating for it |
| `Sha256Test` | `remex-internal` | The hash against the test vectors of FIPS 180-2 |
| `ProgramCacheTest` | `remex-server` | The cache keeps binaries by hash, and drops the least recently used first |
| `DatetimeTest` | `remex-kotlinx-datetime-server` | Every type of kotlinx-datetime crosses both ways through a service that depends on the datetime service, and each of its functions gives a program what kotlinx-datetime gives for the same call, failures included |
| `CloseableScopeTest` | `remex-utils` | The closeable scopes that the clients, the servers and the transports build on |

## Special checks

- **Network.** `NetworkTest` drops the sockets of Ktor's test engine while calls, flows, callbacks
  and installs are in flight. It proves that they go on over the next socket. It cannot prove it for
  a real network, whose timing the test engine does not reproduce.
- **Fuzzing.** `FuzzTest` sends a remote server the messages of valid sessions, with values changed,
  dropped or repeated, and messages cut short or left out. It proves that a broken message fails
  only the session that sent it, never the server, for the mutations that it draws. It cannot prove
  it for every message.
- **Load.** `StressTest` opens many sessions at once on a remote server with its default limits, and
  builds a large collection and a long flow. It proves that a usual program stays within those
  limits. It measures nothing.
- **Workers.** `WorkerTest` and `WorkerTransportTest` stand a `MessageChannel` in for the worker, so
  both sides run on the one thread of Node.js or of the page. They prove the protocol of the
  transport. `WorkerScriptTest` starts a real worker in a browser, from a hand-written script that
  sends back what it receives. It proves that `WorkerClientTransport` starts a worker and that a
  connection crosses between two threads. It cannot prove it for a Remex server, since no test
  builds one as the script of a worker.
- **The IDE.** No test runs the plugin in IntelliJ IDEA or Android Studio. The plugin is built for
  their versions of Kotlin, and a module opened in them shows whether the generated declarations
  resolve.
