# References

The values of a program: what a reference is, how to make one from a Kotlin value, how to combine
references, and how to hold them in variables. [Programs](../programs.md) tells how to create the
program around them, and [Control flow](control-flow.md) how to branch and loop on them.

## Table of contents

- [What a reference is](#what-a-reference-is)
- [Literals](#literals)
- [Operators and comparisons](#operators-and-comparisons)
- [Values that may be null](#values-that-may-be-null)
- [Variables](#variables)
- [`by` or `=`](#by-or-)
- [Things to know](#things-to-know)

## What a reference is

The body of a program runs on the client to be recorded, before the server computed anything. So
a body never holds a value of the server. It holds references: names for the values that the
server will have when the program runs.

```kotlin
val described by client.programs.creating(String.adapter, String.adapter) { query ->
    // query is a StringReference: the text that a run of the program gets
    val clean by query.Trim().Lowercase()

    // A ListReference of Note.Reference: the list that the server will find
    val found by Search(clean)

    // An IntReference, then a BooleanReference
    val many by found.Size GreaterThan Literal(1)

    // A Note.Reference, and its fields
    val first by found[Literal(0)]

    first.Title + Literal(" #") + first.Id.ToString()
}
```

Each Kotlin type has its reference, which has the members of that type with capitalized names:

| Kotlin type | Reference |
|---|---|
| `Int`, `String`, `Boolean` and the other builtins | `IntReference`, `StringReference`, `BooleanReference` |
| A model `Note` | `Note.Reference`, whose fields are references |
| A nullable type `String?` | `OptionalReference<StringReference>` |
| `List<Note>`, `Set<String>`, `Map<String, Int>` | `ListReference`, `SetReference`, `MapReference` of references |
| An enum `Priority` | `EnumReference<Priority>` |
| A sealed model `Block` | `SealedReference<Block>` |
| A resource marker `Notebook` | `ResourceReference<Notebook>` |
| A `Flow<Note>` | `FlowReference<Note.Reference>` |

These types rarely appear in a body, since Kotlin infers them. They show in the signature of a
helper function, or in an [inline function](../services/inline-functions.md).

## Literals

`Literal` turns a Kotlin value into a reference, a constant of the program:

```kotlin
val limit by Literal(20)
val greeting by Literal("Hello ") + first.Title
```

A value that the body reads from the client, like a setting, becomes a constant the same way, as
in `Literal(settings.limit)`. Its value is the one that the client held when it built the
program, at the first call. A value that changes between two runs belongs in the input.

The functions of the standard library take Kotlin values for their plain parameters too, as in
`note.Title.StartsWith("Draft")` or `Echo("done")`.

## Operators and comparisons

The arithmetic operators, the ranges and the indexing keep their Kotlin form. The comparisons and
the logic are infix functions:

| In Kotlin | In a program |
|---|---|
| `a + b`, `a - b`, `a * b`, `a / b`, `a % b` | The same |
| `a..b`, `list[i]`, `map[key]` | The same |
| `a == b`, `a != b` | `a Equals b`, `a NotEquals b` |
| `a > b`, `a >= b`, `a < b`, `a <= b` | `a GreaterThan b`, `a GreaterThanOrEqual b`, `a LessThan b`, `a LessThanOrEqual b` |
| `a && b`, `a \|\| b`, `!a` | `a And b`, `a Or b`, `!a` |
| `value.toString()`, `"$value"` | `value.ToString()` |

Kotlin's `==`, `>` and `&&` give a Kotlin `Boolean` at once, which only the client could compute.
A program needs a `BooleanReference`, which the server computes, hence the named functions.

`And` and `Or` skip their right side when the left one decides, like `&&` and `||`. So a call on
the right runs only when it is needed:

```kotlin
// Exists is not called for a negative id
val known by (id GreaterThan Literal(0L)) And Exists(id)
```

## Values that may be null

A nullable value is an `OptionalReference`. `Null` stands for Kotlin's `null`, and `Optional`
wraps a value where a nullable one is expected.

```kotlin
// subtitle(id) returns a String?
val subtitle by Subtitle(id)

// A fallback, like ?:
val text by subtitle OrElse Literal("no subtitle")

// A test, like == null
val missing by subtitle.IsNull()

// A transform of a value that is not null, like ?.let
val length by subtitle.Let { it.Length } OrElse Literal(0)
```

| In Kotlin | In a program |
|---|---|
| `null` | `Null`, or `Null(Int)` when nothing gives its type |
| `value == null`, `value != null` | `value.IsNull()`, `value.IsNotNull()` |
| `value ?: fallback` | `value OrElse fallback` |
| `value!!` | `value.OrThrow()` |
| `value?.let { ... }` | `value.Let { ... }` |

The fallback of `OrElse` runs only when the value is `null`, and the body of `Let` only when it
is not.

## Variables

`by` stores a value in a variable of the program. A `val` holds it for good, and a `var` changes:

```kotlin
// Computed once, where it is written
val size by found.Size

// A variable that starts from a Kotlin value, then changes
var count by 0
count += Literal(1)

// A variable that starts from a reference
var total by size
total = total * Literal(2) + count

// A variable that starts from null
var best by Null(String)
best = Optional(text)

// A variable typed wider than its first value, like Kotlin's `var title: String? = text`
var title: OptionalReference<StringReference> by text
title = Null
```

A variable lives on the server, in the run of the program. The lambdas and the tasks of the
program read and change it too.

## `by` or `=`

A reference held with `=` is not a variable. It names an expression, which the program computes
where the name is used:

```kotlin
val list by MutableListOf(Int.adapter)

// An expression: the size when it is read
val live = list.Size

// A variable: the size now
val stored by list.Size

list.Add(Literal(7))

// live is 1, stored is 0
```

What `=` reads again depends on what the expression is made of:

| Held with `=` | When it is computed |
|---|---|
| A property, an operator or a comparison, like `list.Size` or `count + Literal(1)` | At each use |
| An operation of a reference, like `count.ToString()` or `Optional(count)` | At each use |
| A function of the standard library that takes neither a lambda nor a comparator, like `list.First()` or `list.IsEmpty()` | At each use |
| A function of the standard library that takes a lambda or a comparator, like `list.Count { ... }` or `list.MaxWith(comparator)` | Once, where it is written |
| A function that the server runs, like `Search(query)` or `name.Trim()` | Once, where it is written |

The first three only build an expression. The last two write statements into the program, so
`=` names their result.

**Hold a value with `by`**, which always stores it once. Keep `=` for the case where the new
value is wanted on purpose.

## Things to know

- **The compiler warns when a value held with `=` follows something that changes.**
  `REEVALUATED_REFERENCE` tells when such a value reads a variable or a mutable collection, as in
  `val first = list.First()` on a list that the program changes. It cannot look inside a helper
  function of the application, nor inside an inline function that takes a lambda, and takes both
  for calls that keep their result. Hold a value with `by` there too.
- **`==` and `toString()` do not compile on a reference.** `note.Title == "Draft"` would compare
  the reference itself on the client, and `"$title"` would print it, while the program is
  recorded. The compiler reports both. Use `Equals` and `ToString()`.
- **Values of different kinds do not combine.** Comparing an `IntReference` with a
  `StringReference` is reported by the compiler, where Kotlin would only give `false`.
- **A `Null` needs a type from somewhere.** `Null` takes the type of the variable, the branch or
  the parameter that it joins. Alone, as in `var count by Null`, nothing types it and the
  compiler reports it. Write `Null(Int)`.
- **What a block gives stays in that block.** The scope of a block, or the element that a `For`
  over a flow hands to its body, cannot be kept in a Kotlin variable and used once the block
  ended. The client throws when it builds the program. Hold the value with `by` inside the block,
  and use that variable afterwards.
- **A constant is fixed when the program is built.** `Literal(settings.limit)` reads the setting
  once, at the first call. Pass what changes in the input.
- **`Double.ToString()` follows the platform of the server.** A server on JS gives `"1"` for
  `1.0`, where the JVM, native and Wasm give `"1.0"`, as Kotlin does.
