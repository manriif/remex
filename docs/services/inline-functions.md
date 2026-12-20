# Inline functions

The functions of a service that the client writes itself, out of other functions, with the program
DSL. [Programs](../programs.md) tells how to write that DSL, and [The client
side](client-side.md) where the client service stands.

A function marked `@Inline` has no implementation on the server. The client service writes its
body with the program DSL, and each program that calls it gets that body in place of the call,
like a Kotlin `inline` function. It fits a helper that every program of a service would repeat.

## Table of contents

- [Declaring and writing one](#declaring-and-writing-one)
- [Calling one](#calling-one)
- [Lambdas that run later](#lambdas-that-run-later)
- [Things to know](#things-to-know)

## Declaring and writing one

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    fun search(query: String): List<Note>

    fun delete(id: Long)

    // Written by the client service, out of the two functions above
    @Inline
    fun countOf(query: String): Int

    @Inline
    fun purge(query: String, drop: (Note) -> Boolean): Int
}
```

```kotlin
@ClientService(NotesService::class)
class NotesClientService {

    context(provider: Provider)
    override fun <R> BlockScope<R>.countOf(query: StringReference): IntReference =
        Search(query).Size

    context(provider: Provider)
    override fun <R> BlockScope<R>.purge(
        query: StringReference,
        drop: BlockScope<R>.(Note.Reference) -> BooleanReference
    ): IntReference {
        var deleted by 0

        For(Search(query)) { _, note ->
            If(drop(note)) {
                Delete(note.Id)
                deleted += Literal(1)
            }
        }

        return deleted
    }
}
```

The compiler plugin gives the client service the function to override, so its signature is
checked. Three things differ from the declaration:

- **It is an extension of `BlockScope<R>`**, the scope of a program body, with the `Provider` of
  the client service as its context. The body is written like the body of a program.
- **Each parameter is a reference**, like `StringReference` for a `String`, since the body is
  recorded and not run. The receiver of the declaration, if it has one, comes first as `receiver`.
- **Each lambda is a lambda of the DSL**, which takes and gives references, like `drop` above.

| Declared type | Type in the client service |
|---|---|
| `Int`, `String` and the other builtins | `IntReference`, `StringReference` |
| A model `Note` | `Note.Reference` |
| A sealed model `Block` | `SealedReference<Block>` |
| A nullable type `Int?` | `OptionalReference<IntReference>` |
| A `List<Note>` | `ListReference<Note.Reference>` |
| A resource marker `Notebook` | `ResourceReference<Notebook>` |
| A lambda `(Note) -> Boolean` | `BlockScope<R>.(Note.Reference) -> BooleanReference` |

## Calling one

A program calls an inline function like any function of the service:

```kotlin
val drafts by client.programs.creating(String.adapter, Int.adapter) { query ->
    CountOf(query)
}

val purged by client.programs.creating(String.adapter, Int.adapter) { prefix ->
    Purge(Literal("")) { note -> note.Title.StartsWith(prefix) }
}
```

The server never sees `countOf` nor `purge`. It runs their bodies as a part of the program that
called them, so adding an inline function needs no change on the server.

## Lambdas that run later

A lambda of an inline function may return from the program, like a lambda of a Kotlin `inline`
function. A lambda that the body hands to something that runs later, like the filter of a flow,
cannot. Mark it `@Crossinline`, like Kotlin's `crossinline`. Its scope in the client service is
then `BlockScope<*>`:

```kotlin
// In the service: the lambda runs when the flow is collected
@Inline
fun Flow<Note>.titled(@Crossinline keep: (Note) -> Boolean): Flow<String>
```

```kotlin
// In the client service
context(provider: Provider)
override fun <R> BlockScope<R>.titled(
    receiver: FlowReference<Note.Reference>,
    keep: BlockScope<*>.(Note.Reference) -> BooleanReference
): FlowReference<StringReference> =
    receiver.Filter { note -> keep(note) }.Map(String.adapter) { note -> note.Title }
```

```kotlin
// In a program
Changes().Titled { note -> note.Title.StartsWith(prefix) }
```

## Things to know

- **Only programs call an inline function.** Its body is program DSL, which needs a program. The
  client gets no direct call for it.
- **An inline function takes and gives values, not everything.** It takes builtins, models,
  composites, resources, handles, type parameters, and the collections, pairs, flows and
  comparators of them. A generic model is refused, and a case of a sealed model is passed as its
  sealed class.
- **Its lambdas take no receiver and are not `suspend`.** They are recorded with the program, so
  they suspend when the functions that they call do.
- **The client service writes the default of a parameter.** A parameter that has a default is
  `null` in the client service when the program leaves it out, since a compiled service keeps no
  default expression. The body gives the value then.
- **A type parameter stands for any reference.** The body cannot read a value of a type parameter,
  only pass it on.
- **Overloads that differ only by their type arguments need a name each**, like `sum` on
  `Iterable<Byte>` and on `Iterable<Int>`. The client service would implement two functions that
  Kotlin/Wasm mixes up. Name the function that implements each one, as in
  `@Inline(member = "sumOfByte")`.
- **The compiler takes an inline function without a lambda for an expression.** What such a
  function gives is mostly an expression of its values, like `list.First()`, which a program
  computes again at each use when it holds it with `=`. So the compiler warns there when the
  values change, even for a function that keeps its result.
  [References](../programs/references.md#by-or-) tells the rule. Hold the result with `by`.
- **An inline function is compiled into each client.** Changing its body changes the programs of
  the clients that are rebuilt, and nothing on the server. So a fix in an inline function reaches
  users with a new client, not with a new server.
