# Control flow

How a program branches and loops: `If`, `When`, `For`, `While`, `Do` and `Try`.
[References](references.md) tells about the conditions and the values that they take, and
[Failures](failures.md) about what happens when nothing catches a fault.

The DSL has the control flow of Kotlin, with capitalized names. Kotlin's own `if` and `for` would
run on the client, once, while the program is recorded. `If` and `For` record a branch or a loop
that the server runs with the values of each run.

| In Kotlin | In a program |
|---|---|
| `if`, `else if`, `else` | `If`, `ElseIf`, `Else` |
| `when { }`, `when (subject) { }` | `When { }`, `When(subject) { }` |
| `value if guard ->`, `else if guard ->` in a `when` | `Equals(value).If(guard) { }`, `ElseIf(guard) { }` |
| `for (x in list)` | `For(list) { loop, x -> }` |
| `while (condition) { }` | `While(condition) { }` |
| `do { } while (condition)` | `Do { While(condition) }` |
| `break`, `continue` | `loop.Break()`, `loop.Continue()` |
| `try`, `catch`, `finally`, `throw` | `Try`, `Catch`, `Finally`, `Throw` |
| `return` | `Return(value)` |

## Table of contents

- [If](#if)
- [When](#when)
  - [Guards](#guards)
  - [A When that covers every value](#a-when-that-covers-every-value)
- [For](#for)
- [While and Do](#while-and-do)
- [Try](#try)
- [Where a condition runs](#where-a-condition-runs)
- [Things to know](#things-to-know)

## If

`If` takes a condition and a block. Alone, it is a statement:

```kotlin
If(score LessThan Literal(0)) {
    Echo("negative")
}
```

With an `Else`, it gives the value of the branch that ran, which a `val` holds with `by`:

```kotlin
val label by If(score GreaterThan Literal(90)) {
    Literal("excellent")
}.ElseIf(score GreaterThan Literal(50)) {
    Literal("passed")
}.Else {
    Literal("failed")
}
```

The last expression of a branch is its value, and every branch gives the same type.

## When

A `When` without subject takes a condition per branch, in parentheses, and runs the first branch
whose condition holds:

```kotlin
val size by When {
    (score GreaterThan Literal(1000)) { Literal("large") }
    (score GreaterThan Literal(100)) { Literal("medium") }
}.Else {
    Literal("small")
}
```

The parentheses hold the whole condition. Kotlin gives a body in braces to the expression right
before it, so a body written after a condition of several parts would belong to its last part
alone. One pair of parentheses goes around them all:

```kotlin
((score GreaterThan Literal(100)) And (score LessThan Literal(1000))) { Literal("medium") }
```

A `When` with a subject reads the subject once, then takes the values that it may equal and the
ranges or the collections that may hold it:

```kotlin
val kind by When(score) {
    Equals(0) { Literal("zero") }
    In(1..9) { Literal("digit") }
    Equals(10, 100, 1000) { Literal("round") }
}.Else {
    Literal("number")
}
```

A branch takes Kotlin values, like `Equals(0)`, or references, like `Equals(limit)`. A subject that
may be `null` takes `Equals(Null)`, like Kotlin's `null ->`:

```kotlin
val kind by When(Subtitle(id)) {
    Equals(Null) { Literal("none") }
    Equals("Cold flows", "Hot flows") { Literal("flows") }
}.Else {
    Literal("other")
}
```

The enums, the sealed models and the composites have a `When` of their own, as [Sealed models
and enums](../services/sealed-models-and-enums.md) and
[Composites](../services/composites.md#using-a-composite) show.

### Guards

A branch of a `When` with a subject takes a guard, like Kotlin's `value if guard ->`. The branch
is written without its body, and `If` gives it the guard and the body:

```kotlin
val advice by When(level) {
    // Runs when the level is High and the guard holds
    Is(Level.High).If(retries GreaterThan Literal(3)) { Literal("give up") }

    // Runs for the High levels that the guard let through
    Is(Level.High) { Literal("retry") }

    // Tests a condition alone, whatever the level
    ElseIf(offline) { Literal("wait") }
}.Else {
    Literal("go on")
}
```

The branches are tested in their order. A guard runs only when its condition matched, and a guard
that does not hold leaves the subject to the branches below. `ElseIf` is Kotlin's `else if`: a
branch on a condition alone, tested in its place.

A guard may follow several conditions, which Kotlin's `when` does not allow. The branch then runs
when any of them matches and the guard holds:

```kotlin
Is(Level.Low, Level.High).If(retries GreaterThan Literal(3)) { Literal("give up") }
```

The guard of a case of a sealed model is a lambda, which reads the value as that case. Such a
branch takes one case, or one sealed class with `In`:

```kotlin
Is(Block.Image).If({ image -> image.Width GreaterThan Literal(800) }) { image ->
    Literal("wide ") + image.Url
}
```

### A When that covers every value

Some subjects have values that are all known: an enum, a sealed model, a sealed hierarchy of
objects and a `Boolean`. Like Kotlin's `when`, a `When` on such a subject gives its value without
an `Else` once its branches take every value:

```kotlin
val label by When(level) {
    Is(Level.Low, Level.Medium) { Literal("calm") }
    Is(Level.High) { Literal("alert") }
}
```

A subject that may be `null` has one value more, which `Is(Null)` takes, like Kotlin's `null ->`:

```kotlin
val label by When(Urgency(id)) {
    Is(Null) { Literal("unknown") }
    Is(Level.Low, Level.Medium) { Literal("calm") }
    Is(Level.High) { Literal("alert") }
}
```

Like in Kotlin too, such a `When` must take every value or an `Else`, even as a statement. The
compiler plugin reports the values that the branches leave out as `NON_EXHAUSTIVE_WHEN`.

A branch counts when it takes values of the subject and nothing else:

| Subject | The branches that count |
|---|---|
| An enum | `Is` on entries |
| A sealed model | `Is` on a case, `In` on a sealed class, which stands for the cases below it |
| A sealed hierarchy of objects | `Is` on what an object stands for, `Equals` on an object |
| An enum that a composite maps | `Equals` on entries |
| A `Boolean` | `Equals(true)`, `Equals(false)` |
| An enum, a sealed model or a sealed hierarchy of objects that may be `null` | `Is(Null)` as well |

A branch with a guard, an `ElseIf`, a branch on collections or ranges and `Equals` on a reference
never count, since the program only knows at run time whether they match.

Any other `When` gives a value only with an `Else`, like an `If`.

## For

`For` runs its body for each element of a collection, a map, a range or a flow. The body gets
two things: the control of the loop, then the element.

```kotlin
// A collection
For(Search(query)) { loop, note ->
    If(note.Title.StartsWith("Flows")) {
        loop.Continue()
    }

    text = text + note.Id.ToString()
}

// A range, upwards or downwards
For(Literal(1)..Literal(3)) { _, number ->
    text = text + number.ToString()
}

For(Literal(3) DownTo Literal(1)) { _, number ->
    text = text + number.ToString()
}

// A map, whose entry splits into its key and its value
For(stock) { _, (item, count) ->
    text = text + item + count.ToString()
}
```

The control replaces `break` and `continue`: `loop.Break()` leaves the loop, and
`loop.Continue()` goes to the next element. Name it `_` when the body does not use it. Each loop
gives its own control, so an inner loop leaves an outer one through the control of the outer
loop, like a labeled `break`:

```kotlin
For(Literal(1)..Literal(3)) { outer, row ->
    For(Literal(1)..Literal(3)) { _, cell ->
        If(row * cell Equals Literal(4)) {
            outer.Break()
        }
    }
}
```

A `For` over a flow collects it, and suspends while it waits for the next element, as
[Flows](flows.md) tells.

## While and Do

`While` tests its condition before each turn. `Do` tests it after, so its body runs at least once.
The body of a `Do` ends with the `While` that carries its condition:

```kotlin
While(count LessThan limit) {
    count += Literal(1)
}

Do {
    attempts += Literal(1)
    While(attempts LessThan limit)
}
```

Both bodies get the control of their loop, like `For`.

## Try

`Try` runs a block, with `Catch` branches by fault and a `Finally`. `Throw` raises a fault.

```kotlin
val text by Try {
    Delete(id)
    Title(id)
}.Catch(NoteNotFound) { missing ->
    Literal("no note ") + missing.Data.Id.ToString()
}.Finally {
    Echo("done")
}
```

[Faults](../services/faults.md#in-a-program) tells what a `Catch` takes and what its branch reads.

## Where a condition runs

A condition, like any expression, runs where Kotlin would run it. The condition of a `While` runs
before each turn. The one of an `ElseIf`, or of a branch of a `When`, runs only when the program
reaches that branch, and the guard of a branch only when its condition matched. So a call written
in a condition is not made for nothing:

```kotlin
// Exists is called only when the id is not negative
val kind by If(id LessThan Literal(0L)) {
    Literal("negative")
}.ElseIf(Exists(id)) {
    Literal("found")
}.Else {
    Literal("missing")
}
```

## Things to know

- **A Kotlin `if` is not an `If`.** `if (verbose) { Echo("...") }` is decided on the client when
  the program is recorded, from a Kotlin `Boolean`. It cannot test a reference, whose value does
  not exist yet. Use `If` for whatever depends on a value of a run.
- **A `When` holds expressions only.** A `by` variable, an assignment, a `Return` or an `If`
  written between its branches does not compile, like in Kotlin's `when`. Write the statement
  before the `When`, or inside a branch.
- **Chain the branches in one statement.** An `If`, a `When` or a `Try` kept in a Kotlin variable
  and given a branch later, or a second `Else`, fails when the client builds the program.
- **A statement `When` on an enum covers every entry too.** `When(level) { Is(Level.High) {
  Echo("alert") } }` does not compile, although it gives no value. Kotlin refuses the same `when`
  on an enum, a sealed class or a `Boolean`, so that a new entry is never skipped in silence. Add
  the missing branches, or an empty `.Else { }`.
- **The compiler only reads the branches that the source shows.** Branches that a Kotlin loop or
  a function writes are not seen by `NON_EXHAUSTIVE_WHEN`, and neither is an entry kept in a
  Kotlin variable. The client then checks the `When` when it builds the program, so a value left
  out fails at the first call instead. Write such a `When` with an `Else`.
- **A branch without its body is no branch.** `Is(Level.High)` alone waits for its `If`, and
  the compiler reports it as `BRANCH_WITHOUT_BODY`. Give it a body, or a guard and a body.
- **A `When` that covers every value can still match none.** It then fails with a
  `NoWhenBranchMatchedException`, like Kotlin's. A call that returns a case unknown to the
  client fails before, so this only happens for an enum or a sealed hierarchy of objects that a
  [composite](../services/composites.md) maps, when the mapper of the server gives a value that
  stands for none of those that the client knows. A direct caller gets Kotlin's exception on the
  JVM, Android and JS, and a `RuntimeException` on Native and Wasm, where Kotlin keeps its own
  class internal.
- **A `Boolean` that may be `null` takes an `Else`.** `Equals(true)`, `Equals(false)` and
  `Equals(Null)` together still give no value. Such a subject shares its `When` with the other
  nullable builtins, like an `Int?`, whose values are not all known. Write the last of the three
  branches as the `Else`.
- **`Break` and `Continue` stay in their task.** A task that the body of a loop starts, like an
  `Async`, or a lambda that the body passes to a server function, cannot leave the loop around
  it. The compiler reports it.
- **Branches that give different cases of a sealed model name its sealed class**, as [Sealed
  models and enums](../services/sealed-models-and-enums.md#things-to-know) tells.
- **A helper function called in a `When` is written on `ExpressionScope`.** The branches of a
  `When` are an `ExpressionScope`, where no statement stands. A helper declared on `BlockScope`
  does not resolve there. Declare a helper that only gives a value on `ExpressionScope`.
