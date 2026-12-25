# Models

The classes of an application that cross the boundary: how to declare one, how each side handles
it, and where it may go. [The values that cross](values.md) lists the types that its fields take,
and [Sealed models and enums](sealed-models-and-enums.md) and [Generics](generics.md) continue
with the models that have cases or type parameters.

## Table of contents

- [Declaring a model](#declaring-a-model)
- [A model on each side](#a-model-on-each-side)
- [Where a model may go](#where-a-model-may-go)
- [Defaults](#defaults)
- [Models inside models](#models-inside-models)
- [A model with an order](#a-model-with-an-order)
- [Things to know](#things-to-know)

## Declaring a model

A model is a class marked with `@Model`. Its values cross as the values of the properties of its
primary constructor, its fields.

```kotlin
@Model
class Note(val id: Long, val title: String)

@Model
class Query(val text: String, val tags: Set<String>, val limit: Int?)

@Service(id = "app.Notes")
interface NotesService {

    fun find(query: Query): List<Note>

    fun pinned(): Note?
}
```

The class is concrete and has a primary constructor, whose parameters are all properties, like
`val id: Long`. A property declared in the body does not cross. A field takes any of [the values
that cross](values.md), another model included.

## A model on each side

A direct call takes and returns instances of the class:

```kotlin
val found: List<Note> = client.find(Query("kotlin", setOf("work"), limit = null))
val title: String? = client.pinned()?.title
```

A program holds a reference to a model. It reads the fields with a capital letter, each one a
reference too, and builds a model from references, with the names of the fields:

```kotlin
@Model
class Summary(val count: Int, val titles: Flow<String>)

val summarize by client.programs.creating(Query, Summary) { query ->
    val found by Find(query)

    Summary(
        count = found.Size,
        titles = found.Map { note -> note.Title }.AsFlow()
    )
}

val summary: Summary = summarize(Query("kotlin", emptySet(), limit = 1))
```

`creating(Query, Summary)` names the adapters of the input and of the output. The compiler plugin
gives each model a companion that is its adapter, so the name of the class is enough. It also gives
the model its reference, `Note.Reference`, which is the type that a program holds.

A nullable field takes an optional reference in a program. `Optional(value)` wraps a value, and
`Null` leaves it empty:

```kotlin
val narrowed by client.programs.creating(String.adapter, Int.adapter) { text ->
    Find(Query(text, SetOf(Literal("work")), Optional(Literal(1)))).Size
}
```

## Where a model may go

One model fits a function and a program, as what they take and as what they return. What it holds,
at any depth, decides where it may go. The compiler plugin checks it at each use.

| A model that holds | A function takes it | A function returns it | A program takes it | A program returns it |
|---|---|---|---|---|
| Only values | Yes | Yes | Yes | Yes |
| A `Flow` | Yes | No | Yes | Yes |
| A `FlowCollector` | Yes | No | Yes | No |
| A callback of the client | Yes | No | Yes | No |
| A handle of the server | Yes | Yes | No | No |

Three rules explain the table:

- **A flow, a collector and a callback live as long as a call.** So only an input holds a
  collector or a callback, and a function gives a flow only as its own result, declared
  `Flow<T>`. A function that takes a flow or a collector inside a model is `suspend`.
- **A program returns flows alone or inside a model**, like `Summary` above, since the program
  builds that model itself.
- **A handle never leaves the server.** So only a program passes it from one function to another.

The values of a callback, the fields of a [fault](faults.md), what a [composite](composites.md)
maps to and the type arguments of a [generic function](generics.md#generic-functions) hold none
of the four.

## Defaults

A program gives every field of a model that it builds. A model that is also marked `@Defaulted`
lets it leave out the fields that have a default value, like the parameters of a function.

```kotlin
@Model
@Defaulted
class Filter(val text: String, val limit: Int = 20, val owner: String? = null)

@Service(id = "app.Notes")
interface NotesService {

    fun latest(filter: Filter): List<Note>
}
```

```kotlin
// A direct call leaves the defaults to Kotlin
val notes = client.latest(Filter("kotlin"))

val latest by client.programs.creating(String.adapter, Int.adapter) { text ->
    // Null leaves a field out, and the server computes its default
    val all by Latest(Filter(text, Null, Null))

    // A value sets it
    val one by Latest(Filter(text, Optional(Literal(1)), Null))

    all.Size + one.Size
}
```

In a program, a field that has a default is an optional reference, since it may be left out. For a
field that is nullable too, like `owner`, `Null` asks for the default, and `Optional(Null)` gives
a `null` instead.

## Models inside models

A model holds other models, directly or in a collection. A model that holds itself goes through a
collection:

```kotlin
@Model
class Folder(val name: String, val notes: List<Note>, val folders: List<Folder>)
```

## A model with an order

A model that implements `Comparable` keeps its order in programs. A program compares two of its
values with `LessThan` and the other comparisons, and takes it as a key wherever it takes a
number, as in `Sorted`, `MaxBy` or `CompareBy`:

```kotlin
@Model
class Version(val major: Int, val minor: Int) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor)
}

@Model
class Release(val name: String, val version: Version)

@Service(id = "app.Releases")
interface ReleasesService {

    fun releases(): List<Release>
}

val outdated by client.programs.creating(Version, Boolean.adapter) { installed ->
    val newest by Releases().MaxBy { it.Version }

    // Whether a release is newer than the installed version
    newest.Version GreaterThan installed
}
```

The order is the one of `compareTo`, whatever the fields are. The server runs it: it builds both
values back from their fields, as it does for a [composite](composites.md).

## Things to know

- **Only sealed hierarchies have subclasses.** An abstract or open model, or a field typed by a
  plain interface, is refused: an open hierarchy has no fixed list of classes to send. Declare a
  [sealed model](sealed-models-and-enums.md) when a value takes several shapes.
- **A model cannot hold itself through a field**, like `Node(val next: Node?)`. A model crosses as
  the values of all its fields, so such a field would never end. Hold it in a collection, like
  `Folder` above, or make it a case of a sealed model.
- **Two fields cannot differ only by their first letter.** Programs read `title` and `Title` both
  as `Title`, so the compiler plugin asks to rename one.
- **A function named like a model may hide it.** A function `note(id: Long, title: String)` is
  called `Note(id, title)` in programs, exactly as the model `Note` is built. The compiler plugin
  refuses a function whose call fits both. Rename the function.
- **A field that a server adds to a model needs care.** An older client does not send it.
  [Evolution](evolution.md#models) tells which fields a server may add.
- **The server orders a model through a service that crosses it.** A program that compares a
  model which no function of the services of the client takes or returns fails when it is built,
  since no server could build its values back. Make a function cross the model: in a parameter,
  in a result, or in a field of another model.
- **A generic model and a case of a sealed model have no order in programs**, even when their
  class implements `Comparable`. Comparing them does not compile. Sort them by a field, or with a
  `Comparator`.
- **A model that holds a flow, a collector or a callback is not compared.** Those three live as
  long as a call, so the server cannot build the value back to compare it. The program fails
  where it compares one.
