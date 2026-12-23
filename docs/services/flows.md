# Flows

The functions of a service that return, take or feed a flow, and how the elements cross.
[Flows](../programs/flows.md) tells how a program reads and produces flows, and [The values that
cross](values.md) lists the other types.

A flow crosses in four places:

| Declaration | The client | The server |
|---|---|---|
| `fun changes(): Flow<Note>` | Collects the flow that the call returns | Returns a flow, which Remex collects for the client |
| `suspend fun total(sizes: Flow<Int>): Int` | Passes a flow, which the server pulls | Collects it like any flow |
| `suspend fun titles(query: String, sink: FlowCollector<String>)` | Passes a collector | Emits into it |
| A field of an input model | Passes the flow or the collector in the model | Reads the field |

## Table of contents

- [Returning a flow](#returning-a-flow)
- [Taking a flow](#taking-a-flow)
- [Feeding a collector](#feeding-a-collector)
- [Inside an input model](#inside-an-input-model)
- [How far a flow runs ahead](#how-far-a-flow-runs-ahead)
- [Things to know](#things-to-know)

## Returning a flow

A function that returns a `Flow` sends its elements to the client as they come:

```kotlin
@Service(id = "app.Notes")
interface NotesService {

    fun changes(): Flow<Note>
}

// Server: a plain Kotlin flow
override fun changes(): Flow<Note> = store.changes
```

```kotlin
// Client: the server starts its flow when the collection starts
client.changes().collect { note -> println(note.title) }
```

The direct call is not suspend, and calling it starts nothing. Like any cold flow, it runs each
time it is collected: the server calls the function, collects its flow, and stops it when the
client stops collecting. Cancelling the collection cancels the flow on the server.

## Taking a flow

A suspend function takes a flow of the client. The server pulls its elements while it collects:

```kotlin
suspend fun total(sizes: Flow<Int>): Int

// Server
override suspend fun total(sizes: Flow<Int>): Int = sizes.fold(0) { total, size ->
    total + size
}
```

```kotlin
val total = client.total(flowOf(1, 2, 3))
```

## Feeding a collector

A suspend function takes a `FlowCollector` of the client, and emits into it:

```kotlin
suspend fun titles(query: String, sink: FlowCollector<String>)

// Server
override suspend fun titles(query: String, sink: FlowCollector<String>) {
    store.search(query).forEach { sink.emit(it.title) }
}
```

```kotlin
client.titles("Draft") { title -> println(title) }
```

The function returns once it emitted everything. Each `emit` waits until the client took the
element, as in Kotlin.

A client that does not need that wait buffers its collector. The server then sends the elements
in batches while the function goes on, and the call still returns once the collector took them
all:

```kotlin
val titles = FlowCollector<String> { title -> println(title) }

client.titles("Draft", titles.buffered())
```

`buffered` takes the capacity of Kotlin's `buffer`, and the window of the connection by default.

## Inside an input model

A model that a function takes may hold a flow or a collector among its fields:

```kotlin
@Model
class Upload(val name: String, val chunks: Flow<Int>)

suspend fun upload(upload: Upload): Int
```

```kotlin
val size = client.upload(Upload("photo", flowOf(3, 4)))
```

## How far a flow runs ahead

A flow that crosses does not send one element per round trip. The collector grants its producer a
number of elements, the window of the connection, and the producer runs ahead by that many and no
further. So the server does not fill the client with elements that it is not ready to read, and a
slow collector slows its producer down.

The window is 64 elements, the default buffer of Kotlin's flows, and 1024 over the Ktor
transport, where each grant takes a round trip. A program sets it for one flow with
[`Buffer`](../programs/flows.md#buffering).

## Things to know

- **A flow that crosses runs ahead of its collection**, by its window, like a Kotlin flow behind
  `flowOn`. So the side effects of its producer come earlier than the collection. A program that
  must not let a producer run ahead collects it through `Buffer(Channel.RENDEZVOUS)`, which hands
  each element over when it is asked for.
- **A collector costs a round trip per element until the client buffers it.** It takes each
  element before the `emit` of the server returns. Over a network, pass it through `buffered()`,
  or return a flow, whose elements cross by windows.
- **A buffered collector that fails ends its call.** The `emit` of its element returned already,
  so the server cannot throw the exception there, as it does for a collector that is not
  buffered. The client cancels the call and throws the exception to its caller.
- **A function returns a flow only as its whole result**, declared `Flow<T>`. A model that it
  returns cannot hold one, since the flow would outlive the call. A
  [program](../programs/flows.md) returns flows inside a model, so let a program build that model.
- **A function that returns a flow is not suspend**, and its result is not nullable: its flow runs
  when it is collected, and an empty flow stands for no element. A function that takes a flow or a
  collector is suspend, since both live as long as the call.
- **A hot flow is refused**, like `StateFlow`. Return a `Flow`, and share it on the client with
  `stateIn` or `shareIn`.
- **A flow holds no flow**, and neither does a collection: `Flow<Flow<Int>>` and
  `List<Flow<Int>>` are refused. The elements of a flow are values that cross whole.
- **A flow that reads a resource ends when its own code completes it.** Remex does not tie a flow
  to a resource, since a flow may read several resources or none. Complete the flow when its
  resource closes. The server stops it anyway once the client stops collecting, or once the
  session ends.
