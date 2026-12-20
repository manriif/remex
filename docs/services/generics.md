# Generics

Generic models and generic functions: how to declare them, how a client names their type
arguments, and what a server may do with a value whose type it does not know. [Models](models.md)
tells how a plain model crosses.

## Generic models

A model takes type parameters, like any Kotlin class. Each use gives them a type:

```kotlin
@Model
class Page<T>(val items: List<T>, val next: String?)

@Service(id = "app.Notes")
interface NotesService {

    fun notes(after: String?): Page<Note>

    fun tags(after: String?): Page<String>
}
```

A direct call needs nothing more, since the compiler plugin reads the type of each function:

```kotlin
val page: Page<Note> = client.notes(after = null)
```

A program names the adapter of a generic model with the adapters of its type arguments, and gives
them first when it builds one:

```kotlin
// The adapter of Page<String>
val titles by client.programs.creating(output = Page.Adapter(String.adapter)) {
    val page by Notes(Null)

    // A Page<String> built from references
    Page(String.adapter, page.Items.Map { note -> note.Title }, page.Next)
}

val result: Page<String> = titles()
```

The adapter of a builtin is `Int.adapter` or `String.adapter`, and the one of a model is its
companion, as in `Page.Adapter(Note)`. A nullable type argument takes a nullable adapter, like
`Page.Adapter(Int.adapter.nullable)` for a `Page<Int?>`.

## Generic functions

A function takes type parameters too. Its direct call and its program function both take the
adapter of each type argument first, in the order of the type parameters:

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    fun <T> repeat(value: T, times: Int): List<T>
}
```

```kotlin
val texts: List<String> = client.repeat(String.adapter, "x", 2)
val notes: List<Note> = client.repeat(Note, Note(1, "Ideas"), 2)

val repeated by client.programs.creating(String.adapter, Int.adapter) { text ->
    Repeat(String.adapter, text, Literal(3)).Size
}
```

The server implements the function as it is declared, without any adapter:

```kotlin
override fun <T> repeat(value: T, times: Int): List<T> = List(times) { value }
```

## Things to know

- **The server does not know the type of a value of a type parameter.** In `repeat` above, `value`
  is not a `String` nor a `Note` on the server: it is the data that the client sent, kept as it
  came. The function may store it, return it, put it in a collection and compare it, and two
  values are equal when all their fields are. Its `toString()` is not the text of the value, and
  the server only gives back values that it was given. A function that must read the value takes
  its real type instead.
- **A type argument is plain data.** It holds no flow, no collector, no callback and no object of
  the server, since a value of a type parameter crosses as its fields alone.
- **A type parameter takes no bound**, like `<T : Comparable<T>>`. The server could not use the
  bound on a value that it does not know.
- **A property or an operator cannot be generic.** Neither has room for the adapter that a call
  gives first. Declare a function.
- **A generic model is neither a fault nor a sealed model.** Give the fault or the sealed
  hierarchy concrete types.
- **A generic model holds itself only with its own type parameters**, in their order, like
  `Tree<T>(val children: List<Tree<T>>)`. With other arguments, like `Nest<T>(val inner:
  List<Nest<List<T>>>)`, each level would be another model, so the compiler plugin refuses it.
