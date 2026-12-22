# Client callbacks

The lambdas of the client that a function of the server calls back, like a confirmation or a
progress report. [Lambdas](lambdas.md) tells about the lambdas that a program writes, which run
on the server instead.

A parameter marked `@ClientCallback` is a lambda that stays on the client. The server calls it
while its function runs, and each call is a round trip: the server asks, the client runs its
lambda, and the answer comes back.

| | A lambda of a program | A client callback |
|---|---|---|
| Declared as | A parameter of a function type | The same, marked `@ClientCallback` |
| Written with | The program DSL | Plain Kotlin |
| Runs on | The server | The client |
| A call costs | Nothing more | A round trip |
| Reads | The variables of its program | Anything on the client, like the screen |

## Declaring a callback

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    // Asks the client whether to overwrite each note
    suspend fun restore(path: String, @ClientCallback overwrite: suspend (String) -> Boolean): Int

    // An optional callback
    suspend fun export(@ClientCallback progress: (suspend (Int) -> Unit)? = null): Int
}
```

The server implements the function with a Kotlin lambda, and calls it like any other:

```kotlin
override suspend fun restore(path: String, overwrite: suspend (String) -> Boolean): Int =
    notes.count { overwrite(it.title) }

override suspend fun export(progress: (suspend (Int) -> Unit)?): Int {
    progress?.invoke(50)
    progress?.invoke(100)
    return notes.size
}
```

## Passing a callback

A direct call passes a Kotlin lambda:

```kotlin
val restored = client.restore("notes.zip") { title -> title.startsWith("Draft") }

val exported = client.export { percent -> println("$percent %") }
```

A program cannot write a callback, since what it writes runs on the server. It passes the callback
that its input holds, a field of a function type:

```kotlin
@Model
class Backup(val path: String, val overwrite: suspend (String) -> Boolean)

val restore by client.programs.creating(Backup, Int.adapter) { backup ->
    Restore(backup.Path, backup.Overwrite)
}

val restored = restore(Backup("notes.zip") { title -> title == "Ideas" })
```

A callback that throws fails the call of the server. The function gets the failure as the fault
that the client recognized, as [Faults](faults.md) tells, and may catch it.

## Things to know

- **A callback is suspend exactly when its function is.** A suspend callback suspends its
  function until the client answers. One that is not suspend blocks a thread of the server while
  it waits. Its function is then implemented as
  [`@Blocking`](server-side.md#blocking-functions), in a source set of JVM and native targets
  only, since JS and Wasm have no thread to block. Prefer a suspend function.
- **A callback takes and gives simple values**: builtins, models, enums, the composites of the
  standard library like `Duration`, and values of a type parameter. A collection or a map is
  refused, as is a composite that the service declares itself. Pass a model that holds what the
  composite maps to instead.
- **Only `null` is the default of a callback**, for a nullable one, as for `progress` above.
- **A callback works while its function runs.** A server that keeps a callback and calls it once
  the program or the direct call ended gets a failure, since the client no longer waits for it.
  For events that come later, return a [flow](flows.md) that the client collects.
- **A lambda parameter is a callback or a lambda of a program, never both.** With the annotation,
  a direct call gives a Kotlin lambda, and a program only passes one on. Without it, a program
  writes the lambda, and the function has no direct call, as
  [Lambdas](lambdas.md#passing-a-lambda) tells. To offer both, declare the function twice under
  two names, like `restore` above and a `restoreOverwriting` without the annotation. Both reach
  the server as a Kotlin lambda of the same type, so one implementation calls the other.
- **A program passes a callback with its exact type.** Kotlin lets a lambda that takes a `Note?`
  stand for one that takes a `Note`, but a program cannot pass it so: the client reads the values
  of a callback as its field declares them. Declare the field of the input with the type that the
  function takes.
- **Each call of a callback waits for the client.** A function that calls a callback for each of
  a thousand notes costs a thousand round trips. Ask once for a batch when the network is slow.
