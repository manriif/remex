# Collections

The lists, sets, maps and arrays of a program: how to build them, read them, transform them and
change them. [The standard library](standard-library.md) tells about the functions of the other
types, and [The values that cross](../services/values.md) how a collection crosses.

A collection of a program lives on the server. The program holds a reference to it, calls the
functions of Kotlin's collections on it with capitalized names, and only what it returns crosses
to the client.

## Table of contents

- [Building a collection](#building-a-collection)
- [Reading and transforming](#reading-and-transforming)
- [Changing a collection](#changing-a-collection)
- [Returning a collection](#returning-a-collection)
- [Things to know](#things-to-know)

## Building a collection

```kotlin
// From its elements, like listOf, setOf and mapOf
val ids by ListOf(Literal(1L), Literal(2L))
val seen by SetOf(Literal(1L), Literal(2L))
val stock by MapOf(Literal("ink") To Literal(2), Literal("paper") To Literal(5))

// Empty and mutable: the adapter tells the type of the elements
val tags by MutableListOf(String.adapter)
val counts by MutableMapOf(String.adapter, Int.adapter)
```

`To` makes a pair, like Kotlin's `to`. An empty collection takes the adapter of its elements,
since no element gives their type: `Int.adapter` for a builtin, or the companion of a model, as
in `MutableListOf(Note)`.

A function of a service that returns a `List<Note>` gives a list too, which the program reads
the same way.

## Reading and transforming

```kotlin
val listed by client.programs.creating(String.adapter, String.adapter) { query ->
    val notes by Search(query)

    // Size, index and membership
    val count by notes.Size
    val first by notes[Literal(0)]
    val known by seen.Contains(first.Id)

    // The functions of Kotlin's collections take lambdas of the program
    val titles by notes.Map { note -> note.Title }
    val drafts by titles.Filter { title -> title.StartsWith("Draft") }

    // Sorting by a key, or with a comparator made of keys
    val byTitle by notes.SortedBy { note -> note.Title }
    val byId by notes.SortedWith(CompareBy { note -> note.Id })

    drafts.JoinToString(", ")
}
```

The lambdas are written with the program DSL, and run on the server like the rest. A function
that reads a map gives an optional, as in Kotlin: `stock[item]` may be `null`, and
`stock.GetValue(item)` throws when the key is missing.

A [`For`](control-flow.md#for) loops over a collection or over the entries of a map.

## Changing a collection

A mutable collection changes in place, with the functions and the operators of Kotlin:

```kotlin
val ids by MutableListOf(Long.adapter)
val counts by MutableMapOf(String.adapter, Int.adapter)

For(Search(query)) { _, note ->
    ids += note.Id

    // Counts the notes by the first word of their title
    val word by note.Title.Split(":").First()
    counts[word] = (counts[word] OrElse Literal(0)) + Literal(1)
}

ids[0] = Literal(10L)
ids.Remove(Literal(2L))
```

A collection that a function of a service returns is read-only. `ToMutableList()`,
`ToMutableSet()` and `ToMutableMap()` copy it into one that the program changes.

## Returning a collection

A program gives one output, a builtin value or a model. So a collection leaves a program inside
a model:

```kotlin
@Model
class Found(val titles: List<String>, val counts: Map<String, Int>)

val found by client.programs.creating(String.adapter, Found) { query ->
    Found(
        titles = Search(query).Map { note -> note.Title },
        counts = counts
    )
}
```

## Things to know

- **Hold a size or an element with `by` before changing the collection.** `val size = list.Size`
  names an expression that the program reads again at each use, so it counts the elements that
  are added later. [References](references.md#by-or-) tells why.
- **A collection holds values that cross with it.** Its elements, its keys and its values hold no
  flow and no collector. The compiler reports an adapter like `Int.adapter.flow` where a
  collection takes the one of its elements.
- **A comparison written in the program sorts slower than keys.** `Comparator { a, b -> ... }`,
  `MaxWith` and `MinWith` run their lambda in the program for each pair. A comparator made of
  keys, with `CompareBy`, `ThenBy` and their variants, lets the server sort. Prefer keys.
- **A sort key is comparable.** A key is a builtin value except a `ByteArray`, an enum, which
  orders by its entries, a composite of a comparable type, or [a model that implements
  `Comparable`](../services/models.md#a-model-with-an-order). Any other key does not compile.
- **A set or a map that a function returns converts all its elements at its first read**, since a
  lookup hashes them. A list converts each element when it is read. So reading one element of a
  large returned list is cheap, and reading one of a large returned map is not.
- **`SubList` is a view**, as in Kotlin. Adding to the list or removing from it makes the later
  reads of the sublist throw `ConcurrentModificationException` on a JVM server.
- **A list of values that are not null costs a copy where nullable ones are expected.** Like
  Kotlin, a program gives a `List<Note>` where a `List<Note?>` is expected. The server then copies
  the list with its elements rebuilt. Build the list with the nullable type, as in
  `ListOf(Optional(note))`, when it fills such places often.
- **`GroupByTo` takes a destination of the exact type**, `MutableMap<K, MutableList<T>>`, since
  the standard library puts lists of that type into it.
