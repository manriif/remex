# The standard library

The functions of Kotlin's standard library that a program calls on strings, numbers, durations and
the other builtin types. [References](references.md) tells about the values themselves, and
[Collections](collections.md) about lists, sets and maps.

Remex offers a large part of Kotlin's standard library to programs, as a service that every
client and every server holds. Its functions keep their Kotlin names, capitalized, and their
Kotlin behavior. They run on the server, inside the program.

```kotlin
val cleaned by client.programs.creating(String.adapter, String.adapter) { text ->
    // The functions of String
    val clean by text.Trim().Lowercase().Replace("_", " ")
    val words by clean.Split(" ")
    val shout by words.First().Uppercase()

    // Conversions and numbers
    val total by Literal("40").ToInt() + Literal(2)

    // Durations, created like in Kotlin
    val timeout by Literal(90.seconds) + Literal(30.seconds)

    shout + Literal(" ") + total.ToString() + Literal(" ") + timeout.InWholeSeconds.ToString()
}
```

## Finding a function

A function of Kotlin is found by its name with a capital letter: `trim` is `Trim`, `startsWith` is
`StartsWith`, `toInt` is `ToInt`. A property is capitalized too, like `Length` or
`InWholeSeconds`. They are imported from `remex.client.stdlib.dsl`, which the IDE proposes as the
name is typed.

| Kotlin type | Some of its functions in programs |
|---|---|
| `String`, `Char` | `Trim`, `Lowercase`, `Split`, `Replace`, `Substring`, `StartsWith`, `ToInt`, `Length` |
| `Int`, `Long`, `Double` and the other numbers | The operators, `Abs`, `CoerceIn`, `ToLong`, `ToString` |
| `UByte`, `UShort`, `UInt`, `ULong` | The operators and the conversions |
| `Duration`, `Instant` | The operators, `InWholeSeconds`, `Duration.Parse` |
| `Regex` | `ToRegex`, `Matches`, `Find`, `Replace` |
| `Uuid` | `Uuid.Random`, `Uuid.Parse`, `ToString` |
| Collections, maps and arrays | As [Collections](collections.md) tells |

The [API reference](https://manriif.github.io/remex/docs/) lists them all, under the module
`remex-stdlib`.

## Kotlin values as arguments

A function of the standard library takes a reference for each parameter. For a parameter of a
builtin type, it takes a Kotlin value as well, which saves a `Literal`:

```kotlin
// The same call, with a Kotlin value and with a reference
title.StartsWith("Draft")
title.StartsWith(Literal("Draft"))
```

The receiver is always a reference, since a function is called on it.

## Exceptions

A function fails like its Kotlin counterpart: `ToInt` throws a `NumberFormatException` on a text
that is not a number, and `First` a `NoSuchElementException` on an empty list. A program catches
them with [`Try`](control-flow.md#try), by the names that `remex.client.stdlib.dsl` gives them:

```kotlin
val number by Try {
    text.ToInt()
}.Catch(NumberFormatException) { _ ->
    Literal(0)
}
```

## Things to know

- **Not every function of Kotlin is there.** A function that is missing does not resolve, like any
  unknown name. A service of the application can offer it, or an [inline
  function](../services/inline-functions.md) can build it from the ones that exist.
- **Kotlin's `error(message)` has no counterpart.** `Error(message)` builds the fault of Kotlin's
  `Error` class, like the name of every other throwable does. A program writes
  `Throw(IllegalStateException(message))`, which is what `error` throws.
- **A match of a regex stays on the server.** A `MatchResult` is an object of the server: a
  program reads its `Value` and its `GroupValues` and calls `Next()`, but cannot return it. Its
  `range`, `groups` and `destructured` have no counterpart. Return the texts that the program
  needs.
- **The operators of unsigned numbers cost a call each.** Unsigned numbers are
  [composites](../services/composites.md), so `a + b` on two `UInt` runs as a function of the
  standard library, where the same operator on two `Int` is one instruction. Compute on signed
  numbers in a hot loop.
- **`Double.ToString()` follows the platform of the server**, as Kotlin's `toString` does. A
  server on JS gives `"1"` for `1.0`, where the JVM, native and Wasm give `"1.0"`.
- **A regex runs on the engine of the server.** A pattern behaves as on the platform that runs the
  server, and a pattern that backtracks is stopped by the [limits](../server/limits.md) of a remote
  server, except on JS.
