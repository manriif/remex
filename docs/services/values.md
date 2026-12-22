# The values that cross

The types that a function of a service takes and returns, and that a model holds.
[Services](../services.md) tells how to declare the function, and [Models](models.md) how to
declare the classes of an application.

A value crosses the boundary as data: Remex writes it on one side and builds it again on the other.
The parameters and the results of the functions, and the fields of the models, take these types:

| Kind | Types | Developed in |
|---|---|---|
| Builtins | `Boolean`, `Byte`, `Short`, `Int`, `Long`, `Float`, `Double`, `Char`, `String`, `ByteArray`, `Unit` | This document |
| Types of the standard library | `UByte`, `UShort`, `UInt`, `ULong`, `Duration`, `DurationUnit`, `Instant`, `Uuid`, `Regex`, `RegexOption` | [Composites](composites.md) |
| Collections | `List`, `Set`, `Map`, `Array` | This document |
| Tuples | `Pair`, `Triple` | This document |
| Models | Classes marked `@Model`, generic or not | [Models](models.md), [Generics](generics.md) |
| Types with cases | Sealed hierarchies of models, enums | [Sealed models and enums](sealed-models-and-enums.md) |
| Composites | Value types that a service maps to a builtin or to a model | [Composites](composites.md) |
| Flows | `Flow` and `FlowCollector`, in a few places | [Flows](flows.md) |
| Objects of the server | Resource markers, handle markers and lambdas | [Resources and handles](resources-and-handles.md), [Lambdas](lambdas.md) |

Each type may be nullable, like `String?` or `List<Note?>?`.

## An example

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    // A nullable parameter
    fun rename(id: Long, title: String?): Boolean

    // Collections of builtins, nullable or not
    fun stats(ids: List<Long>, tags: Set<String>?): Map<String, Int>

    // A pair of two types of the standard library
    fun window(): Pair<Instant, Duration>

    fun content(id: Long): ByteArray
}
```

A direct call passes and receives the Kotlin values themselves:

```kotlin
val renamed: Boolean = client.rename(1, null)
val stats: Map<String, Int> = client.stats(listOf(1, 2), tags = null)
val (start, length) = client.window()
```

A program holds references to the same values, and passes references:

```kotlin
val described by client.programs.creating(output = String.adapter) {
    val stats by Stats(ListOf(Literal(1L), Literal(2L)), Null)
    val window by Window()

    stats.GetValue(Literal("ids")).ToString() + Literal(" ") + window.Second.ToString()
}
```

`Literal` turns a Kotlin value into a reference, and `Null` stands for Kotlin's `null`.
[References](../programs/references.md) tells how a program handles each kind of value.

## Collections

A collection crosses with all its elements. A direct call that returns a list of a thousand notes
receives the thousand notes, in one message.

In a program, a collection that a function returns stays on the server. The program reads the
elements that it needs, and only what it returns crosses. So a program that searches a thousand
notes and returns the title of one sends one string.
[Collections](../programs/collections.md) tells how a program reads and builds them.

The elements, the keys and the values of a collection are values that cross with it. So a
collection holds no `Flow`, no `FlowCollector` and no lambda, which live as long as a call.

## Tuples

A `Pair` or a `Triple` crosses as its two or three values, like `window()` above. A direct call
gets Kotlin's own class. A program reads `First`, `Second` and `Third` on its reference.

## Things to know

- **A type outside the table does not compile.** A class that is not a model, an interface or
  `Any` has no fields that Remex could send, so the compiler plugin reports the function that
  names it. Mark the class with `@Model`, declare a [composite](composites.md) for a value type
  of a library, or name the object with a [marker](resources-and-handles.md) when it must stay on
  the server.
- **A star projection is refused**, like `List<*>`. Remex could not tell what the elements are.
  Name the type of the elements, or make the function [generic](generics.md).
- **A hot flow is refused**, like `StateFlow` or `SharedFlow`. The flows of Remex are cold: each
  collection starts its producer. Declare a `Flow`, and make it hot on the client with `stateIn`
  or `shareIn`.
- **`BigDecimal` and `BigInteger` are not builtins**, since common Kotlin has neither. Map them
  with a [composite](composites.md) of the service.
- **The types of kotlinx-datetime come with their own modules.** `LocalDate`, `TimeZone` and the
  others cross once a service lists the datetime service, as
  [kotlinx-datetime](../libraries/kotlinx-datetime.md) tells.
