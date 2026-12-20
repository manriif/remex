# Sealed models and enums

The types whose values take one of several cases: sealed hierarchies of models, enums, and sealed
hierarchies of objects. [Models](models.md) tells how a plain model crosses, and
[Control flow](../programs/control-flow.md) how a program branches.

| Type | Crosses as | A program tests it with |
|---|---|---|
| A sealed hierarchy of models | Its case, then the fields of that case | `Is`, `As`, `When` |
| An enum | The position of its entry | `Is`, `Equals`, `When`, the comparisons |
| A sealed hierarchy of objects | The position of its object | `Is`, `Equals`, `When` |

## Table of contents

- [Sealed models](#sealed-models)
- [Enums](#enums)
- [Sealed hierarchies of objects](#sealed-hierarchies-of-objects)
- [Things to know](#things-to-know)

## Sealed models

A sealed model is a sealed interface or class marked `@Model`, whose subclasses are models too. It
is how a value takes several shapes, like the blocks of a note:

```kotlin
@Model
sealed interface Block {

    @Model
    class Text(val text: String) : Block

    @Model
    class Image(val url: String, val width: Int) : Block

    @Model
    data object Divider : Block
}

@Service(id = "app.Notes")
interface NotesService {

    fun blocks(id: Long): List<Block>

    fun render(block: Block): String
}
```

Every class of the hierarchy carries `@Model`, the objects included. A function, a field or a
collection names the sealed class, `Block`, never one of its cases.

A direct call gets Kotlin values, which a Kotlin `when` reads as usual:

```kotlin
val widths = client.blocks(1).sumOf { block ->
    when (block) {
        is Block.Image -> block.width
        is Block.Text, Block.Divider -> 0
    }
}
```

A program holds a `SealedReference<Block>`, and narrows it to read the fields of a case. `When`
runs the branch of the case, and hands it the narrowed value:

```kotlin
val width by client.programs.creating(Long.adapter, Int.adapter) { id ->
    var total by 0

    For(Blocks(id)) { _, block ->
        val width by When(block) {
            Is(Block.Image) { image -> image.Width }
            Is(Block.Text) { text -> text.Text.Length }
            Is(Block.Divider) { Literal(0) }
        }

        total += width
    }

    total
}
```

The `When` takes every case, so it gives its value without an `Else`, like Kotlin's `when` on a
sealed class. It covers every case or takes an `Else`, as [Control
flow](../programs/control-flow.md#a-when-that-covers-every-value) tells, with the guards that a
branch takes.

`Is` tests the case and gives a boolean. `As` reads the value as a case, and throws a
`ClassCastException` when the value is another one, like Kotlin's `as`. `AsOrNull` gives `null`
instead, like `as?`.

```kotlin
val label by If(block.Is(Block.Text)) {
    block.As(Block.Text).Text
}.Else {
    Literal("not a text")
}
```

A program builds a case like the model that it is. An object takes parentheses, since the program
creates a reference to it:

```kotlin
Render(Block.Text(text)) + Literal(" ") + Render(Block.Divider())
```

## Enums

An enum needs no annotation. It crosses as the position of its entry.

```kotlin
enum class Priority { Low, Normal, High }

@Service(id = "app.Notes")
interface NotesService {

    fun priority(id: Long): Priority

    fun raise(priority: Priority): Priority
}
```

```kotlin
// A direct call passes and returns the entries
val raised: Priority = client.raise(Priority.Normal)

val label by client.programs.creating(Long.adapter, String.adapter) { id ->
    val priority by Priority(id)

    // Is compares with an entry
    val urgent by priority Is Priority.High

    // A branch takes one entry or several, and the branches take them all
    val kind by When(priority) {
        Is(Priority.Low, Priority.Normal) { Literal("later") }
        Is(Priority.High) { Literal("now") }
    }

    // Literal turns an entry into a reference
    val lowest by Raise(Literal(Priority.Low))

    kind + Literal(" ") + priority.Name
}
```

A program reads the `Name` and the `Ordinal` of an entry, and compares two entries by their
position, as in `priority GreaterThan Literal(Priority.Low)`. `Literal` and `Name` are imported
from `remex.client.dsl`.

An enum that must cross as something else than its position, like a stable code, is mapped with a
[composite](composites.md).

## Sealed hierarchies of objects

A sealed hierarchy made of objects only crosses like an enum, without any annotation. It fits a
set of constants that has groups:

```kotlin
sealed interface SyncState {

    data object Idle : SyncState

    sealed interface Failed : SyncState {

        data object Offline : Failed

        data object Refused : Failed
    }
}
```

```kotlin
val kind by When(state) {
    Equals(SyncState.Idle) { Literal("idle") }
    Is(SyncState.Failed.Offline) { Literal("offline") }
}.Else {
    Literal("failed")
}
```

`Equals` takes one object. `Is` takes what its argument stands for, like Kotlin's `is`: an object
stands for itself, and the companion of a sealed class stands for its whole class. The compiler
plugin generates the `When`, the `Is` and the `Literal` of the hierarchy in the `dsl` package of
the client service, from where a program imports them.

## Things to know

- **A case is never a declared type.** A field `val cover: Block.Image` does not compile, since a
  case crosses only as a value of its sealed class. Declare the field, the parameter or the
  element with the sealed class, and narrow it in programs with `As`.
- **Values of different cases need the sealed class as their type.** In `If(image) {
  Block.Image(...) }.Else { Block.Divider() }`, Kotlin types the `If` with its first branch and
  refuses the second. In a `When` or a `ListOf`, it infers a type that no value is, which the
  compiler plugin reports as `INCOMPATIBLE_CASES`. Name the sealed class as the type argument, as in
  `If<SealedReference<Block>>(image) { ... }` or `ListOf<SealedReference<Block>>(...)`. A `When`
  takes it as its last type argument, after a `_` for each of the others, as in
  `When<_, _, SealedReference<Block>>(count) { ... }`. `Async` behaves like `If`.
- **A `var` that takes several cases is typed with the sealed class.** `var block by
  Block.Text(title)` is a variable of the case `Text`, so `block = Block.Divider()` does not
  compile. Kotlin gives the variable the type of its first value. Name the sealed class, as in
  `var block: SealedReference<Block> by Block.Text(title)`.
- **A case belongs to one sealed model.** A class that extends two sealed models is refused, since
  each sealed model numbers its cases.
- **An older client fails on a case that it does not know.** A server that adds an entry, an
  object or a case keeps its older clients, but a call that sends one of them the new case fails,
  since that client has no value for it. [Evolution](evolution.md#cases) tells what to do when
  older clients must read every value.
- **Programs see the entries in the order of their client.** Each side numbers the entries as it
  declares them, and the server translates. So `Ordinal` and the comparisons follow the enum that
  the client compiled.
