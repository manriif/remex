# Design

How Remex is built, and why. The [README](../README.md) tells how to use it, and [Things to
know](things-to-know.md) what to keep in mind when using it.

Remex turns a Kotlin interface into a service that a server offers, and Kotlin code into programs
that the server runs next to it. A compiler plugin generates both sides of each service, the client
compiles each program to bytecode, and the server interprets that bytecode against its services,
over a transport that carries plain values.

| Part | Module | What it does |
|---|---|---|
| Compiler plugin | `remex-compiler-plugin` | Checks the services, the models and the programs, and generates their code |
| Gradle plugin | `remex-gradle-plugin` | Applies the compiler plugin, and writes the client API as sources |
| Program compiler | `remex-client` | Records the program DSL, and compiles a program to a `RemexBinary` |
| Bytecode | `remex-internal` | The instructions, the binary, the layouts of the values and the protocol |
| Interpreter | `remex-server` | Runs the bytecode of an invocation, with its tasks, against the services |
| Sessions | `remex-client`, `remex-server` | The handshake, the installs, the invocations, the flows and the resources |
| Stdlib | `remex-stdlib` | The Kotlin standard library, as a service like the others |
| Transports | `remex-transport-*` | Carry messages, each a sequence of primitive values |

## Table of contents

- [Why programs](#why-programs)
- [The compiler plugin](#the-compiler-plugin)
- [The program compiler](#the-program-compiler)
- [The bytecode](#the-bytecode)
- [The interpreter](#the-interpreter)
- [Sessions](#sessions)
- [The stdlib](#the-stdlib)
- [Services](#services)
- [Transports](#transports)
  - [Memory](#memory)
  - [Worker messages](#worker-messages)
  - [Ktor frames](#ktor-frames)
- [Where the code lives](#where-the-code-lives)

## Why programs

A remote procedure call sends one call per message. Code that chains calls, or loops over their
results, pays a round trip at each step, which a network or the boundary of a Web Worker makes slow.
The usual way out is a server function for each sequence that clients need, which moves the logic of
the client to the server, one endpoint at a time.

Remex sends the sequence instead. The client writes it in Kotlin, and the server runs it next to its
services, so the whole sequence costs one round trip. Kotlin code itself cannot travel: most targets
of Kotlin Multiplatform compile ahead of time and load no code at run time, Kotlin/Native has no
class loader, and running a compiler on the server would be heavy and unsafe. So the client compiles
the program to a bytecode of its own, small enough for an interpreter written in common code, which
runs on every target.

The program is written with an embedded DSL rather than a language of its own, so the IDE, the type
checker and the refactorings of Kotlin work on it, and its functions are the functions of the
services, with the types of Kotlin.

## The compiler plugin

The compiler plugin runs on every module that declares, implements or calls a service. It works in
the two phases of the K2 compiler:

- **FIR declares**: the twins of the models, their adapters, the `Faults` interface of each service,
  the interfaces that a server service implements, the companions of the environments, and the
  inline functions of the client services. FIR checkers report what Remex cannot carry, like an open
  model or a recursive field, with the declaration that causes it.
- **IR implements**: the bodies of those declarations, and the registration of every function, fault
  and composite in its client or server service. It also moves the lazy arguments of programs, as
  [The program compiler](#the-program-compiler) tells.

A twin is the shape of a model inside programs: the same fields, as references, capitalized like
every member that programs read. Programs read the twin of their input and build the twin of their
output, and the adapters move values between a model and its twin.

One model fits every place, and every adapter has the same type, `Adapter`. So Kotlin accepts any
model and any adapter anywhere, and the checkers look at each use instead: the types of a
function, and the adapters given to `creating`, to a collection of a program or to a generic
function. A parameter that takes only some adapters is marked with an annotation, which the
checker of the calls reads. [Models](services/models.md#where-a-model-may-go) tells what each
place takes.

The client API, the direct calls and the functions of programs, is not declared by FIR. The IDE
gives no completion and no import to the declarations that a compiler plugin generates, so the
Gradle plugin runs the compiler in a generate mode, where the plugin writes that API as Kotlin
sources with KotlinPoet. Those sources compile with the rest of the module, and the IDE treats them
as the code of the module.

A compiler plugin, rather than a symbol processor, can check the code of programs and declare what
the same module uses, in one plugin to apply. The cost is the tie to the internals of the compiler,
which change from version to version: the plugin is built once for each version of Kotlin and of the
IDE that it supports, with JetBrains' Compiler Plugin DevKit, as [Gradle
plugin](gradle-plugin.md#kotlin-versions) lists.

## The program compiler

The lambda of a program runs once, on the client, at the first run of the program. Running it
records the statements of the program instead of executing them.

- **A reference is an expression.** `a + b` builds an operand that emits its instructions each time
  it is used. `val c by a + b` stores the value in a local of the program, and `c` then reads the
  local. So `=` keeps the expression and `by` the value, which is why a value held with `=` is read
  again at each use.
- **A block records statements.** `If`, `For`, `Try` and the other builders open child blocks,
  closed when the parent block records its next statement. `Break`, `Continue`, `Return`, `Abort`
  and `Throw` leave their block like Kotlin's, through the blocks that they cross.
- **A task copies its frame.** `Launch` and `Async` copy the locals of their parent at launch, so a
  `val` is read by value. A `var` holds a cell, which tasks share like a captured Kotlin `var`.
- **A task carries its value.** The body of an `Async` ends by returning the leaves of its value:
  `ReturnTaskInstruction` for one leaf, and `ReturnValuesTaskInstruction` for several, which the
  task keeps as they are. `Await` pushes them back, and the program stores them in locals. The
  value belongs to the task and not to the `Async` call, so a variable that holds the deferred of
  one `Async`, then of another, reads the value of the task that it waited for. A deferred only
  tells how that value is laid out.
- **An invocable is inlined.** A program or a service function called inside a program adds its
  instructions to the caller, so the server sees one flat program. There is no call between programs
  at run time, so no version skew and no install order between them.
- **A lazy argument runs where Kotlin runs it.** Kotlin computes an argument before the call, so a
  call in the right side of an `And` would be written before the test of its left side. The compiler
  plugin moves the right side of `And` and `Or`, the fallback of `OrElse`, and the condition of a
  `While`, of the `While` ending a `Do` and of an `ElseIf` into a lambda, passed to an overload of
  the same function. The client runs the lambda of an `And`, an `Or`, an `OrElse` or a `Let` until
  it writes. One that writes nothing stays an expression. One that writes, like a call, runs again
  in an `If` that tests the other side, and its value is held in locals. Such a lambda costs a
  second run of its Kotlin code on the client. The conditions of loops and of `ElseIf`, and the
  guard of a branch of a `When`, run where the program tests them.
- **The scopes are layered.** `LiteralScope` holds the literals and the operations, which write
  nothing. `ExpressionScope` adds the calls that give a value, and `BlockScope` the statements. The
  branches of a `When` take an `ExpressionScope`, so only expressions stand between them, as in
  Kotlin's `when`. An inline function writes statements, so one that gives a value writes them
  through `InBlock`, where it is called. Every scope class extends `ExpressionScopeImpl` or
  `BlockScopeImpl` rather than delegating to them: a delegating class repeats each of the hundreds
  of members of the DSL, on every platform, and an inheriting one repeats none. An assignment is a
  statement that no type keeps out of an `ExpressionScope`, since a property has one context for
  its getter and its setter, so the compiler plugin reports a program value set there.
- **A `When` scope writes between its branches.** The label that a branch jumps to when it is not
  taken is placed right after its body, so what the scope writes after a branch, like the call of a
  condition, runs when the program tests the next one. A switch on an enum or a sealed value ends at
  such code, and the branches after it jump from a new switch. A branch with a guard, an `ElseIf`
  and the branch of a null subject are tested in their place, so they end the switch too.
- **A `When` that covers its subject ends with a branch that fails.** Kotlin's `when` on an enum,
  a sealed class or a `Boolean` takes every value or an `else`. The client knows every entry, case
  and object when it records the program, so it checks the branches there, whatever wrote them,
  and a `When` that leaves a value out without an `Else` fails. Otherwise it records a last branch
  that raises `NoWhenBranchMatchedException`, which only a value that a composite maps can reach,
  when the mapper of the server gives one that the client does not know. The server raises it as
  its fault, with no Kotlin exception, since Kotlin keeps its own class internal on Native and
  Wasm. The compiler plugin reports the same gap earlier, from the branches that the source shows.
- **A value is laid out like its Kotlin type.** Kotlin lets a value fill a place of a wider type
  at any depth, like a `List<User>` given as a `List<User?>`. A nullable model, pair or triple has
  a presence leaf that the value lacks. A collection that the program builds takes its layout from
  its elements, since its type is erased when the client runs. Only the compiler sees the type of
  each place, so the compiler plugin converts a value wherever Kotlin widens it: an argument or its
  default, a vararg element or a spread array, a returned value, a variable and the branch of a
  Kotlin `if`.
  `WideningIrGenerator` wraps the value in `widened(value, shape)`, with the `Shape` of the place
  built from its type. A value that is not null takes its presence and a pair or a triple widens
  its parts. The twin of a case holds the fields of its case, where a place of its sealed class
  holds one leaf for any case. It becomes that leaf there, so a variable, a mutable list or a task
  typed with the sealed class reads the case that it holds, whatever the case it got first.
  A list, a set, a map or a flow laid out otherwise gets a `WidenInstruction`, and the
  server rebuilds each element with the presences that it lacks, a flow as each element comes.
  Every value is so laid out like its type from its creation. A literal typed
  `MutableList<User?>` takes `Null` later, a model is built from values laid out like its fields,
  and Kotlin keeps an array exact, so an array is never copied. A collection given to a wider place
  costs a pass over its elements and a new collection. A lambda kept with a narrower result type
  gives its result through a function type, which Kotlin widens without a call to wrap, so the
  generated function passes the shape of its result to `returning`. The client lays out its own
  values, so the pass leaves the module that declares `widened` alone. A callback or a collector of
  the client has no elements on the server to rebuild, so `ClientCallbackReference` and
  `FlowCollectorReference` take only their exact type.
- **`Null` takes the type of its place.** `Null` has no leaves, while a place of type
  `OptionalReference<X>` holds the null leaves of an `X`. The pass converts it there too. A leaf of
  the `Shape` carries the adapter of its type, like `Int.adapter` or the companion of a model, and
  `Shape.Elements` the kind of its collection, so the client builds the value with every leaf null.
  So a `var` of a nullable type starts from `Null`, like a Kotlin `var` from `null`. Where no
  adapter builds the type, like a job or a type parameter, `Null` stays bare, and the other branches
  of an `If` or elements of a collection give it their shape. The compiler reports a `var` by
  `Null` of such a type. The optional of an optional is a defaulted field of a model, which a bare
  `Null` leaves out, so the generated code of the model lays it out.

Kotlin's `==` returns a `Boolean` and `compareTo` an `Int`, which only the client could compute, so
comparisons and equality are infix functions that return references, like `GreaterThan` and
`Equals`. Kotlin's `if` and `for` run while the program is recorded, so the DSL has its own,
capitalized like every function of a program, which sets them apart from the Kotlin code around
them.

Once recorded, one pass folds common sequences of instructions into fused ones, keeping every
instruction that a jump lands on. The result is a `RemexBinary`: the instructions, the constants,
the type of each local, and the layouts of the values that the program exchanges. The client keeps
it for later runs.

## The bytecode

The instructions work on an operand stack and the locals of a frame. Each family has its file in
`remex-internal`:

| Family | What it does |
|---|---|
| Stack, variables, literals | Moves values between the stack, the locals and the constants |
| Jumps | Branches, compares then jumps, and switches over values or sealed cases |
| Operations, conversions | The arithmetic, logic and conversions of the builtin types |
| Calls | Calls a function of a service, by service and by function |
| Lists, maps, sealed values | Builds and reads collections and cases |
| Streams | Produces, collects, pulls and emits the elements of flows |
| Tasks, mutexes, time | Launches and joins tasks, guards their state, waits |
| Resources, lambdas | Closes resources, and defines and calls the lambdas of the program |
| Exceptions | Throws faults, catches them by ancestry, and leaves `Try` blocks |
| Runtime | Echoes, aborts, and fails what a program requires: a value that is not null, a condition, a branch for the subject of a `When` |

A dedicated instruction exists for what programs do at every step, for the tests that decide what
runs next, and for the collection functions that would otherwise loop over each element, like a sum
or a join. The server runs those as one step of Kotlin, rather than interpreting a loop of the
program. The rest is a call: the functions of strings, collections and maps are functions of
the stdlib service, which the server runs like the functions of any service. So the bytecode stays
small, and a new function of the stdlib is no change of the protocol.

The layouts describe each value that crosses, once per program: an input, an output, an element of a
flow or of a callback. A value then crosses as its leaves alone, without a type next to each one.
The layouts of a program find the element of a type by its adapter, and two adapters of the same
type are equal, so a model that holds itself through a collection is laid out once. Faults and the
values that a returned flow captures keep their types, since they cross outside the layouts of
their program.

## The interpreter

The server decodes a binary once, and keeps the installed program for every invocation that runs it.
An invocation is a run: its frame of locals, its operand stack and its catch handlers form its root
task, and each `Launch` or `Async` adds a task, which is a coroutine.

- **One thread per invocation.** The tasks of an invocation run on a view of one thread of the
  server context, so they share their state without locks, as coroutines on one thread do. Two
  invocations run in parallel.
- **Suspending where it waits.** A task suspends at a suspend function, a pull from a flow of the
  client or a lock, and resumes at the same instruction. A wait never replays the program.
- **Blocking functions aside.** A `@Blocking` function runs on the blocking dispatcher. The
  lambdas that it calls run on its thread, like Kotlin lambdas, so a lock that this thread owns
  stays held in them. The thread of the invocation waits meanwhile (`runHolding`), so its tasks
  still run one at a time.
- **Counting as it goes.** The interpreter counts the instructions, the elements and the characters
  against the limits of the session, and checks for cancellation every 256 backward jumps, so a loop
  that never calls a service still stops. A step through many elements spends one instruction per
  element, so one instruction never hides the work of a loop.
- **Measuring when the count runs out.** Each value that a program creates adds an estimate of its
  size to a count. Once the count passes what the memory budget leaves, the invocation walks the
  frames and stacks of its tasks, and every value they reach, each once, so only what it still holds
  counts. Common Kotlin tells nothing of what the garbage collector frees, so counting alone would
  count dropped values forever, and walking at each value would cost more than making it. A server
  without limits does neither.

The interpreter dispatches each instruction by its family, in common code, which the JIT of the JVM
compiles well, and which the other targets run unchanged.

## Sessions

A session is the life of one connection, on both sides. [Wire format](advanced/wire-format.md)
lists what each of its messages holds.

- **Handshake.** The client sends the version of the protocol first, so that a server that cannot
  read it stops before decoding anything else. It then lists its services, each by `id`, with the
  signature of each function and of each fault. The server refuses what it lacks with a `Refusal`
  that points to the client's own declarations, and the client words the message with its names. No
  names of functions cross, only the hashes of their signatures.
- **Installs.** A client installs a program by the SHA-256 of its binary. The server asks for the
  binary only when it does not hold it, hashes what it decoded itself, so that no client passes one
  binary off as another, and keeps the last 64 MiB of binaries for all its sessions. A server
  whose cache is empty would miss every hash, and each miss is a round trip. So it says so when it
  accepts a connection, and that client sends each binary with its install. A local server is
  always in that case when it starts, since it serves the client that starts with it.
- **Invocations.** A direct call is an invocation of a small program, which only gives its inputs
  to one function and returns what the function gave. The server recognizes such a program when it
  is installed, and its function then reads its arguments from the message itself. An invocation
  sends its inputs by their layout, and receives its result or its failure. A failure carries the
  frames of the program, which the client turns into a `ProgramStackTrace`.
- **Values.** A value crosses with nothing built in between. The generated code of its type
  writes it to the message through a `LayoutLeafWriter`, each leaf by its layout, and reads it
  back through a `LayoutLeafReader`. The server decodes an input once into the values that its
  program holds, so every read of the input gives the same value. Only what a program reads is
  built as those values: a list, a set or a map that a function returned leaves as the function
  returned it, and one of the input that a function takes is read from what came. So a program
  that only hands a collection on pays one write and one read of each value.
- **Flows.** An element crosses only with a credit of its collector. The collector grants the window
  of the connection up front, then gives credits back as it takes the elements, in batches of half
  the window, so a flow never runs further ahead than the window, on either side. A collector that
  the caller passes itself takes each element before the emit returns, as a Kotlin `emit` does. A
  function reads a flow of the client from its elements as they came, up to half a window at a
  time, and its emit to a collector of the client suspends only when the collector has no room.
- **Resources.** A session numbers the resources of its client, which hold only these numbers. It
  closes a resource once nothing reaches it, and all of them when it ends. A client that leaves a
  call sends `Cancel`, and drops the reply that was already on its way. The resources that this
  reply was the first to hand over have no handle on the client, so the session closes them when
  the `Cancel` arrives. A resource that another message handed over too may be held, and stays.
- **Closing.** A resource is an `AutoCloseable` or a `SuspendCloseable`, so every close of the
  server may suspend. `SessionResources` closes in two steps for that: a function that does not
  suspend takes what is to close out of the session, then `close` closes it. Most invocations
  take nothing, and end without a suspending call. A suspending `close()` runs under
  `NonCancellable`: the invocation or the session that held the resource may be cancelled, and
  nothing closes a resource after a close that gave up. A close that the client asks for runs
  beside the loop of the session, which goes on reading. Its failure answers the `Release` with
  the `Failed` message of a call, and a program gets the failure of its own `Close()` the same
  way. A resource names no service, so the faults of every service are tried for it. The client
  waits for the answer like for the reply of a call, so a connection that ends first fails the
  close: a normal return always means that the server closed the resource.

## The stdlib

`StdlibService` is the Kotlin standard library as a service: the functions of strings, collections,
maps, arrays, `Regex`, `Duration`, `Instant` and `Uuid`, the faults of the common exceptions, and
the composites of the types that Kotlin has and Remex does not carry as builtins. Its server service
runs the functions that the server does best, like a sort, and its client service writes the others
with the program DSL, like `Filter` with its lambda. Every environment holds it.

Keeping these functions in a service, rather than in the bytecode, lets them follow the semantics of
Kotlin on the server platform, and lets the bytecode stay a small set of instructions.

## Services

A service is declared as Kotlin signatures, so it reads like the API that it gives. Each parameter
and the result of a function cross through the adapter of their type. A function that takes one
plain value, a builtin or a model, registers that adapter. Any other one crosses its arguments
through an
`ArgumentsAdapter`, made of the adapters of its parameters, and a nullable or generic result
through the adapter of its type, like `ListAdapter(Note)`. The plugin writes those adapters as
Kotlin sources, in the `Signatures` object of the client API, since their types name the reference
of each parameter, which only the frontend of the compiler computes. The default values of the
parameters are copied to an object of the service, which the client and the server both call when
a parameter is left out.

A function is known by the hash of its signature, the receiver, the name, the types of the
parameters and the result, and not by its position. So the order of the declarations does not
matter, and a server adds functions without breaking its clients. Faults keep an order, since a
service lists them, and an older client receives a new fault as its nearest parent that it knows.

A signature names an enum or a sealed hierarchy without its cases, which the handshake matches by
name instead. The client lists the keys of its cases in the order of its positions, and the server
builds one table per hierarchy for the session. Programs keep the numbering of their client, since
their range checks and jump tables hold its positions, so the server translates a position where
its readers and writers meet the program. A session whose client numbers every case like the
server translates nothing. Any other pays one map lookup per value that crosses.

A generic function, like `fun <T> repeat(value: T, times: Int): List<T>`, is registered once, and
the server never knows its type arguments. A value of a type parameter crosses as the leaves of its
type argument, like a value of that type, so a program holds one layout per type, and a list that
the function returns is a list like any other. Before the inputs, the client sends one `Int` per
type argument, its shape: the number of its leaves, negative for an argument that takes the null
in its own leaves, like a builtin, a sealed value or a nullable value. A nullable value of any
other argument puts its leaves behind its presence. The server reads and writes such a value by
its shape, and holds its leaves as one value, equal to another when all their leaves are, or as
`null` for a null value of a nullable argument.

The program of a direct call depends on the type arguments, so the client keeps one invocable of
the function for each set of them, by their adapters, and builds its program once. Two adapters of
the same type are equal, like two `Box.Adapter(Int.adapter)`, so a call that builds its adapter in
place finds that invocable too.

A generic function takes a receiver, defaults and callbacks of the client like any other. A
default is a function of the object of the service, generic in the type parameters that its types
hold, and the server calls it with `Any?` for them, like the implementation. A default of a generic
model is a generic function of its companion, which the server calls with the type arguments of the
model that it reads. A callback taking or giving a value of a type parameter, like
`check: suspend (T) -> Boolean`, gets its adapter from that of the type argument.

The twin of a generic model takes the adapter of each type argument first and keeps it, like the
program function of a generic function, as in `Box.Reference(Int.adapter, count)`. So it is generic
in the Kotlin type and in the twin of each argument, like `Box.Reference<Int, IntReference>`, and
types a callback of a type parameter exactly, like
`ClientCallbackReference<suspend (Int) -> Boolean>`. Its type parameters are invariant whatever the
model declares, since a twin of an `X?` is laid out unlike one of an `X`.

A nullable type parameter, like the `next: T?` of a generic model, is laid out like Kotlin types
it: `T?` with `T = String?` is a `String?`, and with `T = Token`, a sealed hierarchy, a `Token?`
in its one leaf. So the server reads a generic model through the substituted Kotlin type, and a
program passes such a value on like any other. The twin lays such a field out with the adapter it
keeps, so an untyped `Null` takes the shape of the argument there.

A model is named the same way, without its fields, which the handshake matches by name and type.
The server keeps, for the session, which of its fields the client knows. Its generated code skips
a field that the client does not know when it writes, and takes its default when it reads, since
the leaves of a value are its fields one after the other. So the client must know its fields in the
order of the server, and holds none that the server lacks. A function with last parameters that
have defaults is registered once more for each count of them, under the signature an older client
knows, so that the client leaves them out.

## Transports

A transport carries messages, each a sequence of primitive values: booleans, numbers, chars, strings
and byte arrays. Remex writes values and never bytes, so each transport carries them the way its
platform does best. [Transports](transports.md) tells how to use each one, and what it guarantees.

### Memory

A connection of the memory transport is a pair of queues, one per direction. A message is the list
of the values written into it, kept as they are, the numbers without a box. Nothing is encoded and
nothing is copied, a byte array included.

### Worker messages

A message of the worker transport is one string that packs its values, where `postMessage` could
take the values themselves. The browser clones an array one value at a time, and Kotlin/Wasm calls
into JavaScript for each value that it puts in or takes out, while a string crosses in one copy and
one call. The packing is the cost: each side writes and reads its values unit by unit.

A value takes units of 16 bits. The first holds its kind and its 10 low bits, and each next one 14
bits more, so a small number takes one unit. A value read as another kind than it was written
fails. A string or a byte array follows its length in the text. On Kotlin/JS, a string over 64
chars and any byte array ride beside the text instead, since the browser copies them faster than
Kotlin/JS reads them unit by unit. On Kotlin/Wasm they stay in the text, since a value beside it
costs a call into JavaScript.

The messages that a side sends in one turn of the event loop leave together, in one `postMessage`
at the end of that turn. So a burst of messages costs one post, and a message alone waits for the
end of its turn.

### Ktor frames

A message of the Ktor transport is a binary frame: its type, its values, then how many messages
its sender received. That count comes last, so a sender writes its values straight into the frame
and adds the count once they are written. The values follow each other without type tags, since
both sides know what they read. An `Int` or a `Long` takes zigzag LEB128, since most of them are
small, and the other numbers take their fixed width. A char is its code, a string its UTF-8 bytes
after their count, and a byte array its bytes after their count.

A short ASCII string is written in place, a byte per char. Any other goes through the encoder of
its platform: `encodeToByteArray`, or `TextEncoder` on JS from 64 chars, where the standard library
writes a string char by char. On JS, a string of 16 bytes or more is read with `TextDecoder`. On
Wasm, an ASCII string is read in one pass, where the standard library builds it through a builder.

`send` does not wait for the socket. It keeps its frame for the socket and returns, and one
coroutine per socket writes the frames in order. So a socket that is slow to take its frames keeps
neither the senders nor the frames that arrive waiting, up to what a side may keep before its
sends wait: 65,536 messages or 16 MiB that the other side did not acknowledge.

The messages of at most 1 KiB that wait for the socket together leave as one frame, a batch, since
a frame costs the socket more than the copy of so few bytes. A batch holds at most 16 KiB, or the
largest frame that the other side takes when that is less. A message alone leaves as it is.

[The Ktor transport](transports/ktor.md#when-a-socket-drops) tells how a connection resumes over a
new socket.

## Where the code lives

[CONTRIBUTING.md](../CONTRIBUTING.md#layout) lists the modules and what each one holds.
