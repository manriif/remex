# Lambdas

The lambdas that a program passes to a function of the server: how a service declares them, how a
program writes them, and what happens when the server keeps one. [Client
callbacks](client-callbacks.md) tells about the lambdas of the client instead, and
[Programs](../programs.md) how to write the program around them.

A function of a service takes a lambda like any Kotlin function, as its last parameter. The
program writes the lambda, so the lambda is part of the program and runs on the server. A function
that calls it a thousand times costs no round trip.

## Table of contents

- [Declaring a function that takes a lambda](#declaring-a-function-that-takes-a-lambda)
- [Passing a lambda](#passing-a-lambda)
- [Lambdas that suspend](#lambdas-that-suspend)
- [Lambdas that the server keeps](#lambdas-that-the-server-keeps)
- [Things to know](#things-to-know)

## Declaring a function that takes a lambda

```kotlin
@Service(id = "app.Notes", handles = [Line::class])
interface NotesService {

    // Calls the action for each note
    fun each(action: (Note) -> Unit)

    // The lambda gives a value back
    fun count(predicate: (Note) -> Boolean): Int

    // A lambda with a receiver
    fun read(id: Long, action: Line.(Int) -> Unit)
}

// A handle marker: a line that the server lends to each call of the lambda
interface Line {

    fun text(): String
}
```

On the server, the lambda is a Kotlin lambda, which the function calls as usual:

```kotlin
override fun each(action: (Note) -> Unit) = notes.forEach(action)

override fun count(predicate: (Note) -> Boolean): Int = notes.count(predicate)

override fun read(id: Long, action: ServerLine.(Int) -> Unit) {
    lines(id).forEachIndexed { index, line ->
        line.action(index)
    }
}
```

A lambda takes values that a function could return, and gives `Unit` or a value that a function
could take. Its receiver is a [resource or a handle marker](resources-and-handles.md), which the
server replaces by the bound class, like `ServerLine` above.

## Passing a lambda

A program passes a lambda in braces, written with the program DSL like the rest of its body. The
lambda reads and changes the variables of the program around it:

```kotlin
val drafts by client.programs.creating(output = Int.adapter) {
    var count by 0

    Each { note ->
        If(note.Title.StartsWith("Draft")) {
            count += Literal(1)
        }
    }

    count
}
```

The last expression of a lambda is its result:

```kotlin
val counted by client.programs.creating(String.adapter, Int.adapter) { prefix ->
    Count { note -> note.Title.StartsWith(prefix) }
}
```

The members of a receiver are called without naming it, as in a Kotlin lambda with a receiver:

```kotlin
Read(id) { index ->
    // Text() is a member of the line
    text = text + index.ToString() + Literal(":") + Text() + Literal(" ")
}
```

Only programs call a function that takes a lambda. A direct call has no program to run it, so the
client gets none for such a function. [Client callbacks](client-callbacks.md#things-to-know)
tells how to offer a direct call next to it.

## Lambdas that suspend

A lambda declared `suspend` may call the suspend functions of a service, and wait:

```kotlin
suspend fun List<Long>.retain(predicate: suspend (Long) -> Boolean): List<Long>
```

A lambda that is not `suspend` cannot. A program that calls a suspend function inside one does not
compile. Declare the lambda `suspend` when its programs need to wait, or let the lambda start a
[task](../programs/tasks.md), which may suspend.

## Lambdas that the server keeps

The server may keep a lambda to call it later, like a listener:

```kotlin
fun addListener(listener: (Note) -> Unit)

fun removeListener(listener: (Note) -> Unit)
```

A lambda written in braces is new at each call, so the server could not find the listener to
remove. A program defines such a lambda once with `by Lambda`, and every function that takes it
gets the same Kotlin lambda:

```kotlin
val renamed by client.programs.creating(String.adapter, Int.adapter) { title ->
    var heard by 0

    // Defined once, so both functions get the same lambda
    val listener: BlockScope<Nothing>.(Note.Reference) -> Unit by Lambda { _ ->
        heard += Literal(1)
    }

    AddListener(listener)
    Rename(Literal(1L), title)

    RemoveListener(listener)
    Rename(Literal(1L), title)

    heard
}
```

The type of the `val` is the type of the lambda in programs: a `BlockScope<Nothing>` that takes
the references of its values.

A lambda that the server keeps past the end of its program still runs when the server calls it,
as an event of that program. It calls the functions of the server as before, and passes them
lambdas of its own. Its captured variables live as long as it does. What the program owned is
gone: its tasks, its flows, the resources that it did not return, and its client, so a request to
the client fails.

## Things to know

- **A lambda comes last, and takes at most 22 values.** A lambda before a plain parameter is
  refused, as is a lambda that takes or gives another lambda. Only `null` can be its default, for
  a nullable lambda.
- **A function that returns a flow takes no lambda.** Its flow runs once the function returned, so
  nothing could run the lambda then. An operator takes none either.
- **A lambda never gives a flow**, even inside a pair or a triple. A resource that it gives stays
  the resource of its program, like one that the program passes to a function.
- **`Break` and `Continue` cannot leave a lambda** for a loop around the function that takes it.
  The server calls the lambda from its own code, which a jump cannot cross.
- **The server tells lambdas apart within one program only.** A lambda defined with `by Lambda` is
  the same function for every call of its program. Another program cannot pass that lambda, so
  removing a listener that an earlier program added needs something that both know, like a handle
  that `addListener` returns.
- **A defined lambda is compiled at its first call.** Passed first to a function that takes a
  suspend lambda, it may suspend. A later function that takes a lambda that is not suspend then
  refuses it when the client builds the program.
- **A lambda that is not suspend runs on the thread that calls it.** A server function that
  switches threads itself, like inside `withContext`, runs the lambda beside the other tasks of
  its program, which share their state without locks. Nothing detects it. Inside a kept lambda
  whose program ended, such a call never returns: it waits for the kept lambda to end. Call such a
  lambda from the thread that entered the function, or declare it `suspend`: a suspend lambda
  always runs on the thread of its program.
- **A `@Blocking` function calls its lambdas on its own thread.** Its program runs nothing else
  until the lambda returns, so the lambda shares no state with another task. A lock that the
  thread owns is still held in the lambda, and in the blocking functions that the lambda calls,
  like the mutex of a database connection.
- **A kept lambda fails outside a service function while its program runs.** Called by a
  background thread of the server before the program ended, it would run beside the program.
  Call it from a service function, or after the program ended.
- **A kept lambda throws once its session ended.** Calling it throws `ExpiredLambdaException`. A
  server that stores lambdas catches it and drops the lambda.
