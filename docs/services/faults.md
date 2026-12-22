# Faults

How an error crosses the boundary: declaring a fault, turning a Kotlin exception into it and back,
and catching it in a program. [Failures](../programs/failures.md) lists every way a program fails,
and [Evolution](evolution.md#faults) tells how the faults of a service change.

A Kotlin exception does not cross as it is. It is a class of one side, and the other side may not
have it. A fault is the data of an error, declared in the shared code like a model. The server
turns the exception that a function throws into a fault, and the client turns the fault back into
an exception of its own.

## Table of contents

- [Declaring a fault](#declaring-a-fault)
- [Faults and exceptions](#faults-and-exceptions)
- [On the client](#on-the-client)
- [In a program](#in-a-program)
- [Things to know](#things-to-know)

## Declaring a fault

A fault is a class marked with `@Fault` that extends another fault, as a Kotlin exception extends
another exception. The service lists it in `faults`.

```kotlin
import remex.stdlib.IllegalStateException
import remex.stdlib.NoSuchElementException

@Fault
class NoteNotFound(val id: Long) : NoSuchElementException("No note $id")

@Fault
class NoteLocked(val id: Long, val owner: String) : IllegalStateException("Locked by $owner")

@Service(id = "app.Notes", faults = [NoteNotFound::class, NoteLocked::class])
interface NotesService {

    fun delete(id: Long)

    fun title(id: Long): String
}
```

The parents above are not the exceptions of Kotlin. They are faults of the same names that
`remex-stdlib` declares in the package `remex.stdlib`, one for each common exception of Kotlin:

| Fault | Its children |
|---|---|
| `Throwable` | `Error`, `Exception` |
| `Error` | `AssertionError`, `NotImplementedError` |
| `Exception` | `RuntimeException`, `CharacterCodingException` |
| `RuntimeException` | `ArithmeticException`, `ClassCastException`, `ConcurrentModificationException`, `IllegalArgumentException`, `IllegalStateException`, `IndexOutOfBoundsException`, `NoSuchElementException`, `NoWhenBranchMatchedException`, `NullPointerException`, `UnsupportedOperationException` |
| `IllegalArgumentException` | `NumberFormatException` |

A fault that extends another fault of the service lists both. The fields of a fault are the
properties of its constructor, like those of a model, and hold plain data.

## Faults and exceptions

The application keeps its own exceptions. The compiler plugin gives the service an interface,
`NotesService.Faults`, with two functions per fault: one that recognizes the fault in an exception,
and one that builds the exception back from the fault.

```kotlin
// The exceptions of the application
class NoteNotFoundException(val id: Long) : kotlin.NoSuchElementException("No note $id")

class NoteLockedException(val id: Long, val owner: String) :
    kotlin.IllegalStateException("Locked by $owner")

// Turns each exception into its fault, and back
interface NotesFaults : NotesService.Faults {

    override fun noteNotFound(throwable: Throwable): NoteNotFound? =
        (throwable as? NoteNotFoundException)?.let { NoteNotFound(it.id) }

    override fun noteNotFound(model: NoteNotFound, cause: Throwable?): NoteNotFoundException =
        NoteNotFoundException(model.id)

    override fun noteLocked(throwable: Throwable): NoteLocked? =
        (throwable as? NoteLockedException)?.let { NoteLocked(it.id, it.owner) }

    override fun noteLocked(model: NoteLocked, cause: Throwable?): NoteLockedException =
        NoteLockedException(model.id, model.owner)
}
```

Both sides implement it, often through one shared interface like `NotesFaults`:

```kotlin
@ServerService(NotesService::class)
class NotesServerService : NotesFaults {

    override fun delete(id: Long) {
        // Crosses as the fault NoteNotFound
        throw NoteNotFoundException(id)
    }
}

@ClientService(NotesService::class)
class NotesClientService : NotesFaults
```

When a server function throws, the server asks each fault of the service whether it recognizes the
exception. The most specific fault that does wins, then the first one declared. When none does,
the server asks the faults of the [dependencies](environments.md#dependencies) of the service the
same way, in the order the service lists them, each one before its own dependencies.

An exception that no fault recognizes crosses as the stdlib fault of its Kotlin class, like
`IllegalArgumentException`, or of the closest parent of that class. So a server function that
throws a plain `IllegalArgumentException("Unlucky")` gives its client an
`IllegalArgumentException` with the same message.

## On the client

A direct call throws the exception that the client service built back:

```kotlin
try {
    client.delete(42)
} catch (exception: NoteNotFoundException) {
    println("No note ${exception.id}")
}
```

## In a program

A program catches a fault with `Try` and `Catch`, without leaving the server. `Catch` takes the
name of the fault, and its branch gives the value of the whole `Try`:

```kotlin
// Tells whether the note existed
val deleted by client.programs.creating(Long.adapter, Boolean.adapter) { id ->
    val found by Try {
        Delete(id)
        Literal(true)
    }.Catch(NoteNotFound) { _ ->
        Literal(false)
    }

    found
}
```

The branch gets the fault that was caught. Its `Data` holds the fields of the fault, and its
`Message` the message, which may be `null`. A `Catch` also catches the faults that extend its own,
so a stdlib fault catches the faults of a service below it:

```kotlin
val text by Try {
    Delete(id)
    Title(id)
}.Catch(NoteLocked) { locked ->
    Literal("locked by ") + locked.Data.Owner
}.Catch(NoSuchElementException) { missing ->
    // Catches NoteNotFound too, which extends it
    Literal("missing: ") + (missing.Message OrElse Literal("?"))
}.Finally {
    Echo(Literal("done"))
}
```

A program throws a fault with `Throw`. The fault is built from references, like a model:

```kotlin
If(id LessThan Literal(0L)) {
    Throw(NoteNotFound(id))
}
```

A fault that a program does not catch ends the program, and its caller gets the exception, like a
direct call. In programs, the name of a fault comes from the `dsl` package of its client service,
and the faults of the standard library from `remex.client.stdlib.dsl`.

## Things to know

- **A fault is not a Kotlin exception.** `throw NoteNotFound(42)` does not compile on the server:
  the server throws its own exception, which a function of `NotesFaults` recognizes. Keep the
  fault for the data and the exception for the code.
- **A fault that no function recognizes never crosses.** A fault listed in the service whose
  recognizing function always returns `null` reaches no client, and the exception crosses as a
  stdlib fault instead. Check both functions of each fault with a test that throws on the server.
- **The exception of a fault extends the exception of its parent fault.** A program catches a
  fault `CardExpired` as its parent `PaymentRefused`. If `CardExpiredException` does not extend
  `PaymentRefusedException`, Kotlin code that catches the parent misses it, where a program
  catches it. Declare the return type of each building function with its exception class, as
  above. The compiler plugin then reports a fault that is built outside the type of its parent.
- **A fault holds plain data.** It outlives the call that raised it, so it holds no resource, no
  flow and no callback, and neither do the models that it holds.
- **The names of the faults of a service are unique.** The name of a fault comes from its class,
  so two classes of the same name in different packages clash.
- **An older client gets a fault that it does not know as its nearest parent.** A server may add
  faults, as [Evolution](evolution.md#faults) tells. A client compiled before a fault existed
  receives the closest parent of that fault that it knows, down to a stdlib fault.
