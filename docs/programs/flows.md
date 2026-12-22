# Flows

How a program reads the flows that it is given, produces flows of its own, and returns them to its
client. [Flows](../services/flows.md) tells how a service declares the functions that return or
take a flow, and how far a flow runs ahead of its collection.

A flow of a program is a `FlowReference`. It comes from three places: the input of the program,
a function of a service, or `Produce`. Like a Kotlin flow, it is cold: an operator gives a new
flow, and nothing runs until something collects it.

## Table of contents

- [Reading a flow](#reading-a-flow)
- [Producing a flow](#producing-a-flow)
- [Returning a flow](#returning-a-flow)
- [Buffering](#buffering)
- [Things to know](#things-to-know)

## Reading a flow

With this input, which carries two flows and a collector of the client:

```kotlin
@Model
class Order(
    val customer: String,
    val quantities: Flow<Int>,
    val lines: Flow<OrderLine>,
    val events: FlowCollector<String>
)

@Model
class OrderLine(val price: Int, val quantity: Int)
```

a program transforms the flows, then collects them:

```kotlin
val priced by client.programs.creating(Order, Int.adapter) { order ->
    var total by 0

    // Operators give a new flow, which runs when it is collected
    val doubled by order.Quantities.Map(Int.adapter) { quantity -> quantity * Literal(2) }

    // For collects a flow, and suspends between its elements
    For(doubled.Filter { it GreaterThan Literal(4) }.Take(Literal(3))) { _, quantity ->
        total += quantity
    }

    // A terminal operator collects it too
    order.Events.Emit(Literal("lines: ") + order.Lines.Count().ToString())

    total
}
```

`order.Quantities` is a flow of the client. The server pulls its elements while the program
collects it, so the client sends them as the program reads them, a window ahead at most.
`order.Events` is a collector of the client, and `Emit` sends it an element.

| Kind | Operators |
|---|---|
| Give a new flow | `Map`, `Filter`, `FilterNot`, `Take`, `TakeWhile`, `Drop`, `DropWhile`, `OnEach`, `Buffer` |
| Collect the flow | `For`, `Count`, `First`, `FirstOrNull` |
| Feed a collector | `Emit`, `EmitAll` |

`Map` takes the adapter of what it gives, as in `Map(Int.adapter) { ... }`, since its lambda
decides the type of the new flow.

## Producing a flow

`Produce` creates a flow whose producer is a block of the program. The block gets a collector,
and what it emits are the elements of the flow:

```kotlin
val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
    Produce(Int.adapter) { collector ->
        // A function of the service that emits into a collector
        CountTo(count, collector)

        collector.Emit(Literal(0))
    }
}

counted(3).collect { value -> println(value) }
```

The producer runs on the server each time the flow is collected, like the block of Kotlin's
`flow { }`. It reads the variables of the program around it.

## Returning a flow

A program returns a flow as its output, with an adapter that ends with `flow`, or inside a model:

```kotlin
@Model
class Titles(val count: Int, val titles: Flow<String>)

val titles by client.programs.creating(String.adapter, Titles) { prefix ->
    val matching by Changes().Filter { note -> note.Title.StartsWith(prefix) }

    Titles(
        count = Search(prefix).Size,
        titles = matching.Map(String.adapter) { note -> note.Title }
    )
}

val result: Titles = titles("Draft")

// The server runs the flow now, and sends its elements as they come
result.titles.collect { title -> println(title) }
```

The program returns at once, with a flow that has not run yet. Each collection by the client is a
new run on the server, which starts from what the flow captured when the program returned it.

## Buffering

A flow that crosses runs ahead of its collection by the window of its connection, as
[Flows](../services/flows.md#how-far-a-flow-runs-ahead) tells. `Buffer` sets that distance for one
flow:

```kotlin
// Hands each element over when it is asked for
matching.Buffer(Channel.RENDEZVOUS)

// Runs ahead by at most 256 elements
matching.Buffer(256)
```

## Things to know

- **A returned flow starts over at each collection.** Each collection runs the producer again,
  from the variables as they were when the program returned the flow. A write to a captured
  variable is lost for the next collection, where a Kotlin flow would keep it. Nothing stays on
  the server between two runs. Keep the state that must last in a
  [resource](../services/resources-and-handles.md) that the client holds.
- **A returned flow cannot hold a handle.** A handle never leaves the server, and getting it again
  at each collection would replay the call that gave it. The server fails with a message that
  tells what to write instead: get the handle inside the flow, as in `Produce(Event) { collector
  -> For(input.Log.Events()) { _, event -> collector.Emit(event) } }`.
- **The element of a flow stays in its loop.** A task that the body of a `For` over a flow starts
  cannot read the element, since the loop moves on while the task runs. The compiler reports it.
  Hold the element with `by` first, so that the task reads what is held.
- **A collector of the client costs a round trip per element.** `Emit` returns once the client
  took the element. A client that buffers its collector removes that wait, as
  [Flows of a service](../services/flows.md#feeding-a-collector) shows. A buffered collector is
  then the way to send values while the program runs, where a returned flow starts once the
  program returned it.
- **A collector is passed with its exact type.** Kotlin lets a collector of `String?` stand for
  one of `String`, but a program cannot pass it so: the client reads what a collector takes as
  its field declares it. Declare the collector of the input with the type that the function
  takes.
- **`Buffer` takes a capacity only.** `Channel.CONFLATED` and the overflow strategies are refused,
  since a window is a number of elements. On a remote server, the
  [limit](../server/limits.md) `flowBuffer` caps it.
- **A side effect in a producer comes earlier than its collection**, by the window of the flow. A
  producer that deletes a note per element has deleted the notes of the window before the client
  read them. Use `Buffer(Channel.RENDEZVOUS)` when each step must wait for the client.
