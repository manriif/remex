# Programs

How to create a program and run it, and where the names of its body come from.
[Concepts](concepts.md) tells what a program is and why its body is recorded,
[Services](services.md) what it calls, and the guides listed [below](#guides) how to write its
body.

A program is Kotlin code that the client writes and the server runs, in one round trip. Its body
is written with the program DSL of `remex-client`: functions with capitalized names, which record
what the server will do.

## Table of contents

- [Creating a program](#creating-a-program)
- [Running a program](#running-a-program)
- [Following a run](#following-a-run)
- [Ending a program](#ending-a-program)
- [Calling services and programs](#calling-services-and-programs)
- [Where the names come from](#where-the-names-come-from)
- [Guides](#guides)
- [Things to know](#things-to-know)

## Creating a program

A program is the delegate of a `val`, created by the `programs` of a client:

```kotlin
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
```

`creating` takes the adapter of the input, the adapter of the output, and the body. The body gets
the input as a reference, here `query`, and gives the output as its last expression, here
`deleted`. The program takes the name of its `val`, which a failure shows.

An adapter tells how a type crosses:

| Adapter | For |
|---|---|
| `Int.adapter`, `String.adapter` and those of the other builtins | A builtin value |
| `Int.adapter.nullable` | A nullable builtin value |
| `Note`, the companion of a model | A model |
| `Page.Adapter(Note)` | A generic model, with the adapters of its type arguments |
| `Int.adapter.flow`, `Note.flow` | A flow of values, as an output |

A program takes one input and gives one output. Several values go in a
[model](services/models.md), which also carries what a builtin cannot, like a flow of the client:

```kotlin
@Model
class Range(val from: Int, val to: Int)

@Model
class Report(val total: Int, val label: String)

val within by client.programs.creating(Range, Report) { range ->
    var total by 0

    For(range.From..range.To) { _, id ->
        If(Exists(id.ToLong())) {
            total += Literal(1)
        }
    }

    Report(total = total, label = Literal("found"))
}

val report: Report = within(Range(1, 10))
```

The input and the output are optional:

| Program | Created with | Run with |
|---|---|---|
| With an input and an output | `creating(String.adapter, Int.adapter) { query -> ... }` | `count("draft")` |
| Without input | `creating(output = Int.adapter) { ... }` | `all()` |
| Without output | `creating(Long.adapter) { id -> ... }` | `remove(3)` |
| With neither | `creating { ... }` | `log()` |

A program without input names its `output`, since an adapter fits both places.

## Running a program

A program runs like a suspend function:

```kotlin
val count: Int = purge("kotlin")
```

The call suspends until the output arrives. It runs in the coroutine of its caller, so cancelling
that coroutine cancels the run on the server. A failure of the program is thrown here, as
[Failures](programs/failures.md) tells.

The first call does two things more. The client builds the program, which records its body and
compiles it, so a mistake that only shows then is thrown by this first call. It then installs the
program on the server, once per session. The later calls send the input alone.

## Following a run

`call` starts a run and returns at once, with a `Call` that follows it:

```kotlin
val call = purge.call("kotlin")

// The lines that the program writes with Echo
call.echoes.collect { line -> println(line) }

val count = call.await()
```

| Member | What it gives |
|---|---|
| `state` | A `StateFlow` of the `CallState`: `Queued`, `Running`, then `Executed` with the output or `Failed` with the cause |
| `echoes` | The lines that the program writes with `Echo`, as a flow that completes with the call |
| `session`, `invocation` | The numbers that the server gives the session and the run, as its observer sees them |
| `await()` | Suspends until the output, or throws the failure |
| `cancel()` | Cancels the run on the server |

`Echo(text)` writes a line to the `echoes` of the call, to follow a program while it runs.
`await` and the `invoke` of a program without input are extensions, imported from
`remex.client.invocable`.

## Ending a program

The body gives its output as its last expression. Two functions end it earlier:

```kotlin
val checked by client.programs.creating(Long.adapter, String.adapter) { id ->
    If(id LessThan Literal(0L)) {
        // Fails the program: its caller gets a ProgramAbortedException with this code
        Abort(Literal(2))
    }

    If(Exists(id)) {
        // Ends the program with this output
        Return(Literal("found"))
    }

    Literal("missing")
}
```

No `Try` of the program catches an `Abort`.

## Calling services and programs

A program calls the members of the services of its client with capitalized names, like
`Search(query)` or `notebook.Add(title)`. [Services](services.md#calling-it) gives the form of
each declaration.

A program also calls another program as a function. The other program is copied into it, so the
server sees one program:

```kotlin
val log by client.programs.creating {
    Echo("checked")
}

val twice by client.programs.creating(String.adapter, Int.adapter) { query ->
    log()
    count(query) * Literal(2)
}
```

## Where the names come from

The names of a body come from five places. The IDE imports them as they are typed.

| Names | Come from | Examples |
|---|---|---|
| The statements of the DSL | The scope of the body, without import | `If`, `For`, `Try`, `Literal`, `Return`, `Echo` |
| The members of a service | The `dsl` package of its client service | `Search`, `Delete`, `Title` |
| The functions of Kotlin's standard library | `remex.client.stdlib.dsl` | `StartsWith`, `Map`, `JoinToString` |
| The adapters | `remex.client.adapter` | `adapter`, `flow` |
| The functions of enums | `remex.client.dsl` | `Literal`, `Name` |

## Guides

| Guide | What it tells |
|---|---|
| [References](programs/references.md) | The values of a program: references, literals, operators, variables and `null` |
| [Control flow](programs/control-flow.md) | `If`, `When`, `For`, `While`, `Do` and `Try` |
| [The standard library](programs/standard-library.md) | The functions of strings, numbers and durations |
| [Collections](programs/collections.md) | Lists, sets, maps and arrays |
| [Flows](programs/flows.md) | Reading, producing and returning flows |
| [Tasks](programs/tasks.md) | Running several things at once on the server |
| [Failures](programs/failures.md) | What the client gets when a program fails, and where it failed |

## Things to know

- **Create a program once, and run it many times.** `creating` makes a new program each time it
  runs, which the client builds and installs again. A client creates at most 65,535 programs, and
  a remote server lets a session install 256 by default. So a program created inside a function
  that is called often ends up failing. Hold it in a property of a class or of a file, and run it
  with each input.
- **Some mistakes show only when the client builds the program**, at its first call. The compiler
  reports many of them, as [Failures](programs/failures.md#mistakes-in-a-body) lists. The first
  call throws an `IllegalStateException` for the others. So run each program once in a test.
- **A program prints only through a `Call`.** `Echo` writes to the `echoes` of the `Call` that
  `call` returns. Running the program like a function drops them. Each line goes to one collector.
- **A `Call` runs on its own.** The run of `call` does not belong to the coroutine that started
  it, so cancelling that coroutine does not stop it. Only `cancel`, or closing the client, does.
  Cancelling reaches the server, which cancels the program, but a function of a service decides
  how soon it stops.
- **A program holds only what its services offer.** It cannot call a Kotlin function of the client
  on a reference, nor read a file of the client. What the client must do goes in a [client
  callback](services/client-callbacks.md), or in the input.
