# Composites

How a value type that is not a model crosses the boundary, like a `Duration` or a class of a
library: through a composite, which maps it to a type that Remex sends. [The values that
cross](values.md) lists the other types, and [Models](models.md) tells when a class is better
declared as a model.

A model is a class of the application, which Remex sends field by field. A composite fits a type
that the application cannot annotate, or whose fields are not what should cross: a color that
crosses as one `Int`, an identifier that crosses as a `String`.

## Table of contents

- [Declaring a composite](#declaring-a-composite)
- [Using a composite](#using-a-composite)
- [The composites of the standard library](#the-composites-of-the-standard-library)
- [Enums](#enums)
- [Things to know](#things-to-know)

## Declaring a composite

A composite is a type and its mapper. The mapper is an object that implements `Mapper`, with one
function per direction:

```kotlin
// A class of a library, which is not a model
class Color(val rgb: Int) : Comparable<Color> {

    override fun compareTo(other: Color): Int = rgb.compareTo(other.rgb)
}

object ColorMapper : Mapper<Color, Int> {

    // What crosses
    override fun map(value: Color): Int = value.rgb

    // The value built back on the other side
    override fun unmap(transfer: Int): Color = Color(transfer)
}
```

The service lists it in `composites`. Its functions and its models then take the type like any
value:

```kotlin
@Model
class Label(val name: String, val color: Color)

@Service(
    id = "app.Notes",
    composites = [Composite(Color::class, ColorMapper::class)]
)
interface NotesService {

    fun colorOf(id: Long): Color

    fun labels(): List<Label>

    // Members of the composite, which run on the server
    val Color.red: Int

    fun Color.brighter(): Color
}
```

The second type argument of `Mapper` is the transfer, what crosses in place of the value. It is a
builtin, like `Int`, or a model made of plain data.

## Using a composite

A direct call passes and returns the values of the type:

```kotlin
val color: Color = client.colorOf(1)
val red: Int = client.red(color)
```

A program handles a composite like a builtin value. `Literal` turns a Kotlin value into a
reference, and the members that the service declares on the type are called on it:

```kotlin
val described by client.programs.creating(Long.adapter, String.adapter) { id ->
    val color by ColorOf(id)

    // Runs on the server, inside the program
    val red by color.Brighter().Red

    // A branch per value
    val known by When(color) {
        Equals(Color(0x112233)) { Literal("ink") }
    }.Else {
        Literal("other")
    }

    // A comparable type sorts and compares
    val darkest by Labels().SortedBy { label -> label.Color }.First().Name
    val visible by color GreaterThan Literal(Color(0x000001))

    known + Literal(" ") + red.ToString() + Literal(" ") + darkest
}
```

A program has no access to the Kotlin members of the type: `color.rgb` does not exist on a
reference. It reads what the service declares, like `Red` above.

The compiler plugin generates the `Literal` and the `When` of each composite in the `dsl` package
of the client service, from where a program imports them. A type that is comparable with itself
orders in programs through its `compareTo`, which the server runs.

The `When` of an enum that a composite maps takes its entries with `Equals`, and gives its value
without an `Else` once it takes them all, like any `When` on an enum. [Control
flow](../programs/control-flow.md#a-when-that-covers-every-value) has the rule.

## The composites of the standard library

`remex-stdlib` declares the composites of these Kotlin types: `UByte`, `UShort`, `UInt`, `ULong`,
`Duration`, `DurationUnit`, `Instant`, `Uuid`, `Regex` and `RegexOption`. Every service uses them
without listing them. A program calls their Kotlin functions with capitalized names, and creates
their values with `Literal`, both imported from `remex.client.stdlib.dsl`:

```kotlin
val late by Reminder(id) GreaterThan Literal(30.minutes)
```

The types of kotlinx-datetime, like `LocalDate`, come the same way with modules of their own, as
[kotlinx-datetime](../libraries/kotlinx-datetime.md) tells.

## Enums

An enum crosses as the position of its entry without a composite, as [Sealed models and
enums](sealed-models-and-enums.md#enums) tells. Map it with a composite to send something else,
like a code that stays the same when entries are added or moved:

```kotlin
enum class Status(val code: Int) { Ok(0), Error(1) }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = value.code

    override fun unmap(transfer: Int): Status = Status.entries.first { it.code == transfer }
}
```

## Things to know

- **The mapper is an object, and its transfer is plain data.** A mapper that is a class, or whose
  transfer holds a flow, a callback or an object of the server, is refused. Both sides call the
  mapper without creating it, and a transfer crosses whole.
- **Both sides run the same mapper.** The client maps what it sends and the server maps it back,
  so a mapper that changes what it writes breaks the clients compiled with the older one. The
  handshake refuses a client whose composite differs, as [Evolution](evolution.md) tells.
- **A subtype of a composite needs no composite of its own.** The mapper of its supertype maps it
  already, like Kotlin passes a subtype where its supertype is expected. Declaring one for it is
  refused.
- **A builtin has no composite.** A `String` or an `Int` crosses as it is, so a composite that
  maps one is refused. Wrap the value in a class of its own, and map that class.
- **A class is a model or a composite, not both.** A value crosses field by field or through a
  mapper, so a `@Model` class that a composite maps, itself or through a supertype, is refused.
  Remove the annotation, or the composite.
- **A module sees only the composites of the services that it declares, implements or lists in an
  environment**, with their dependencies and the standard library. A compiler plugin cannot search
  a library for annotated classes, so an environment that a library ships does not count. A model
  that holds a composite of a library needs an environment in its own module.
  [Environments](environments.md#libraries) tells how a library and its applications share them.
- **The operators of unsigned numbers run on the server**, one call each, since unsigned numbers
  are composites of the standard library.
- **`Literal` is ambiguous for an object that two composites map.** Each composite generates its
  own `Literal`, and Kotlin cannot pick one for an object that belongs to two mapped hierarchies.
  Upcast the object, like `Literal(Encoding.UTF8 as TextEncoding)`.
- **A literal needs a simple transfer.** `Literal(value)` writes the transfer into the program, so
  a composite whose transfer holds a collection or a sealed value has no literal: the client
  throws when it builds the program. Get such a value from a function of the service.
