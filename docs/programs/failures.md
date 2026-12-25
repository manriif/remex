# Failures

What a client gets when a program fails, how to find where it failed, and which mistakes show
before a program ever runs. [Faults](../services/faults.md) tells how the errors of a service
cross, and [Control flow](control-flow.md#try) how a program catches them.

## Table of contents

- [What a failed run throws](#what-a-failed-run-throws)
- [Where a program failed](#where-a-program-failed)
- [Following a program](#following-a-program)
- [Mistakes in a body](#mistakes-in-a-body)
- [Things to know](#things-to-know)

## What a failed run throws

A program fails like Kotlin code. Its failure is thrown by the call that ran it, or by the
`await()` of its `Call`:

| What happened | The client gets |
|---|---|
| A fault that the program does not catch | The Kotlin exception that the client service builds from the fault |
| An exception of the standard library, like an index out of bounds | The Kotlin exception of the same name |
| `Abort(code)` | A `ProgramAbortedException`, with its `exitCode` |
| A limit of a remote server | A `LimitExceededException`, with the name of the `limit` |
| The handshake refused the client | An `IllegalStateException` that names what the server lacks |
| The connection ended during the run | A `ConnectionClosedException` |
| The client was closed during the run | A `CancellationException` |

A program catches the first two with `Try`. It catches neither an `Abort` nor a limit, which end
the run whatever surrounds them.

## Where a program failed

The exception of a failed run carries a `ProgramStackTrace` as a suppressed exception: the
statements of the program that led to the failure, with their source lines. `programStackTrace`
reads it from the exception. Each frame reads `function(file:line)`, where the function is the
program, named after its `val`:

```kotlin
val checked by client.programs.creating(Long.adapter, String.adapter) { id ->
    If(id LessThan Literal(0L)) {
        Throw(NoteNotFound(id))
    }

    Title(id)
}

try {
    checked(-5)
} catch (exception: NoteNotFoundException) {
    // Null in a release build, which records no line
    val trace = exception.programStackTrace

    // Prints the frame of the Throw, like checked(Notes.kt:3)
    println(trace?.frames?.first())
}
```

The trace is `null` when the exception carries none, as in a release build. [Things to
know](#things-to-know) tells how to keep the lines there.

A printed stack trace shows it under `Suppressed:`, so a log of the failure tells the line
without any code. Each cause that the program raised carries its own trace.

The client records the lines when it compiles a program, in every build but the release ones.
[Gradle plugin](../gradle-plugin.md#source-positions) tells how to change that.

## Following a program

Two tools help while a program is written:

- **`Echo(text)`** writes a line that the client reads in the `echoes` of a `Call`, as
  [Programs](../programs.md#following-a-run) shows. It is the `println` of a program.
- **`toString()` of a program** gives its bytecode as text: its constants, its variables and its
  instructions, under the source line that wrote them. It builds the program first, so it also
  tells whether the body is valid, without a server.

## Mistakes in a body

A body is Kotlin code, so Kotlin checks its types. The compiler plugin of Remex adds checks of
its own, and reports these mistakes when the module compiles:

| Mistake | What to write instead |
|---|---|
| `title == other`, or `"$title"` | `title Equals other`, `title.ToString()` |
| Values of different kinds compared or combined | Values of the same type |
| A `Null` that nothing types | `Null(Int)` |
| A statement between the branches of a `When` | The statement before the `When`, or in a branch |
| `Break` or `Continue` inside a task or a server lambda, for a loop around it | A condition inside the task |
| The element of a `For` over a flow, read by a task | A `val` held with `by` before the task |
| A suspend function called in a lambda that is not suspend | A suspend lambda, or a task |
| The scope of an outer block used in a nested one | The scope of the block itself |
| A flow or a collector as an element of a collection | Elements that are values |

The rest shows when the client builds the program, at its first call, as an
`IllegalStateException`:

- **A branch added to an `If`, a `When` or a `Try` that was kept in a Kotlin variable**, after
  another statement, or a second `Else`.
- **A scope, or an element of a flow, kept in a Kotlin variable** and used once its block ended.
- **A suspend function called in a lambda that is not suspend, through a helper function.** The
  compiler does not look inside a helper.
- **A literal of a composite that maps to a collection or to a sealed value.**
- **A program that is too large**: more than 32,767 instructions.

So a program that compiles may still fail at its first call, before it reaches the server. Run
each program once in a test.

## Things to know

- **A release build tells no line.** A release compilation records no source position, so a
  failure there carries no `ProgramStackTrace`. Set `sourcePositions` in the `remex` block of the
  build to record them anyway, which costs bytes in each program.
- **A failure outside the instructions of a program has no frame**, like an internal error of the
  server, or a refused handshake.
- **A lambda kept by the server shows the statement that passed it.** A lambda that is not
  suspend, kept and called later by a suspend function while other tasks of its program call
  service functions too, has no line of its own to show.
- **A limit is not a fault.** A program cannot catch a `LimitExceededException`, and the session
  goes on after it: the next run starts with its limits whole. [Limits](../server/limits.md) tells
  what each one counts.
- **A failing task fails its program.** The client gets the failure of the task, as
  [Tasks](tasks.md#failures) tells.
