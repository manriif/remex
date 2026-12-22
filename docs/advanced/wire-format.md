# Wire format

What Remex writes in each message, value by value, and how a value of each kind is laid out.
[Design](../design.md#sessions) tells why the sessions work this way, and
[Evolution](../services/evolution.md) what a service may change without breaking its clients.

This document is a snapshot of version 1 of the protocol. It helps to read the code and to follow
a message, and it promises nothing: until version 1.0 of Remex, a change of the protocol goes in
without notice. Every listing below is recorded from a real client by `WireTest`, which fails
when a message changes.

## Table of contents

- [Values, not bytes](#values-not-bytes)
- [A call from end to end](#a-call-from-end-to-end)
- [The messages](#the-messages)
- [The handshake](#the-handshake)
- [How a value is laid out](#how-a-value-is-laid-out)
- [Nullable values](#nullable-values)
- [Flows, collectors and callbacks](#flows-collectors-and-callbacks)
- [Failures](#failures)
- [Things to know](#things-to-know)

## Values, not bytes

A message is a sequence of values: booleans, numbers, chars, strings and byte arrays. Remex never
turns a value into bytes. Each transport carries the values its own way, as
[Design](../design.md#transports) tells: the memory transport keeps them as they are, and the
Ktor transport packs them in a binary frame.

No value carries its type, but the fields of a fault and the values that a returned flow
captures. Both sides know what comes next from the layouts of the program, which the client sends
once with the program. So a listing here gives the type that the code writes, then the value:

```
> Invoke | Long 0 | Short -32768 | Int 2 | Int 3
< Executed | Long 0 | Int 5
```

`>` is a message of the client and `<` one of the server. Each direction is recorded in the
order of its sender. The two are put together here as the protocol orders them: an answer after
what it answers. A long message goes on, indented, on the lines below it.

## A call from end to end

`client.add(2, 3)` calls `fun add(a: Int, b: Int): Int`. A direct call is a small program, which
only passes its inputs to one function:

```
> Install | Short -32768 | ...
> Invoke | Long 0 | Short -32768 | Int 2 | Int 3
< Executed | Long 0 | Int 5
```

- **`Install`** names the program by an identifier that the client chose, from -32768 up. What
  follows is the binary of the program, or its hash, as [The messages](#the-messages) tells.
- **`Invoke`** starts an invocation. Its first value is the id of the invocation, from 0 up in
  each session. Then come the program, and the inputs in the order of the parameters.
- **`Executed`** ends it, with the same id and the output.

The invocation follows its install at once. The client waits for no answer in between.

## The messages

After the handshake, a message starts with its kind, one byte, then an id. The id is the one of
the invocation, unless the table says otherwise.

| Kind | Code | From | Then |
|---|---:|---|---|
| `Install` | 0 | Client | `Short` program. `Boolean`: `true` then the binary, `false` then the `ByteArray` of its hash. No id |
| `Binary` | 1 | Client | `Short` program, then the binary. No id |
| `Invoke` | 2 | Client | `Short` program, one `Int` of capacity per collector of the input, then the inputs |
| `Collect` | 3 | Client | `Short` program, the closure of the flow, the layouts of its elements, the `Int` capacity of its collector, then one `Int` of capacity per collector of the input |
| `Cancel` | 4 | Client | Nothing more |
| `Release` | 5 | Client | `Long` resource. The id names the exchange, not an invocation. A `Released` answers it, or a `Failed` with the fault of the close |
| `StreamElements` | 6 | Client | `Long` flow, `Int` count, the elements, then a `Byte`: 0 open, 1 ended, 2 failed with its fault |
| `CollectorAck` | 7 | Client | `Short` collector, `Int` count of elements taken, `Boolean` failed, then the fault |
| `CallbackReply` | 8 | Client | `Long` call, `Boolean` succeeded, then the result or the fault |
| `Echo` | 9 | Server | `String` text |
| `Executed` | 10 | Server | The output |
| `Failed` | 11 | Server | The frames, then the fault. Each cause of the fault starts with its own frames |
| `Aborted` | 12 | Server | `Int` exit code |
| `Crashed` | 13 | Server | `String` text of the error, then the frames |
| `Limited` | 14 | Server | `String` name of the limit |
| `ProgramMissing` | 15 | Server | Nothing more. The id is the program whose hash the server misses |
| `StreamOpen` | 16 | Server | `Long` flow, `Short` place of the flow in the input, `Int` capacity, `Boolean` nested. A nested flow adds the `Long` flow whose element holds it, and the `Int` index of that element |
| `StreamRequest` | 17 | Server | `Long` flow, `Int` count of elements that the client may send more, `Int` index of the element that the server reads, so that the client drops the nested flows of the elements before it |
| `StreamClose` | 18 | Server | `Long` flow |
| `CollectorEmit` | 19 | Server | `Short` collector, `Int` count, then the elements |
| `CallbackCall` | 20 | Server | `Short` callback, `Long` call, then the values |
| `Released` | 21 | Server | Nothing more. The id is the one of the `Release` |

The frames of a failure are an `Int` count, then one `Int` per frame: the places of the program
that the failure went through, which the client turns into source lines.

The binary of a program holds its instructions, its constants, its layouts and its source
positions, as `RemexBinary` encodes them. This document does not detail it.

## The handshake

The first message of each side has no kind.

The client sends the `Short` version of the protocol, then the `Int` count of its services and
each service. A service is its `String` id, then five lists, each an `Int` count followed by its
items:

| List | Each item |
|---|---|
| Functions | The `Long` signature of the function |
| Faults | The `Long` signature of the fault, then the list of its ancestors, each a `Short` service and a `Short` fault |
| Enums and sealed types | Its `Long` key, then the list of the `Long` keys of its cases |
| Models | Its `Long` key, then the list of the `Long` keys of its fields |
| Composites | Its `Long` key |

The server answers with a `Boolean`. `true` is followed by the `Long` number of the session, and
by a `Boolean` that asks for the binaries: a server that holds no program wants each binary with
its `Install`. `false` is followed by the refusal: a text, or what the server lacks, by its place
in those lists.

## How a value is laid out

A value is written as its leaves, one after the other. The listings show the inputs of an
`Invoke` or the output of an `Executed`.

| Value | Written as | Example |
|---|---|---|
| A builtin | The value | `Int 2` |
| A model | Its fields, in the order of its constructor | `Point(1, 2)` is `Int 1 \| Int 2` |
| A list, a set or an array | `Int` count, then each element | `Int 2 \| Int 1 \| Int 2 \| Int 3 \| Int 4` for two points |
| A map | `Int` count, then each key and its value | `Int 2 \| String "a" \| Int 1 \| String "b" \| Int 2` |
| A pair or a triple | Its values | `String "x" \| String "x"` |
| An enum | `Int` position of the entry | `Int 1` for the second entry |
| A sealed model | `Short` case, then the fields of that case | `Short 1 \| Int 7` for `Paint.Solid(7)` |
| A composite | Its transfer | A `Duration` of 1.5 s is `Long 1 \| Int 500000000` |
| A value of a type parameter | The value of its type argument | `String "x"`, or `Int 1 \| Int 2` |
| A resource | `Long` id that the session gave it | `Long 0` |

Nothing separates two fields, and no field has a name. A model in a model is its fields in the
fields of the other. So `Shape("door", origin = null, corners)` with two corners is:

```
> Invoke | Long 0 | Short -32768 | String "door" | Boolean false | Boolean false | Boolean false |
    Int 2 | Int 1 | Int 2 | Int 3 | Int 4
```

The three booleans are its absent `origin`, as the next part tells.

A sealed model and an enum cross by a number. Each side numbers its cases itself, and the
handshake lets the server translate between the two numberings. A sealed model of a single case
sends no number. A call with the case 1 of the client, `Paint.Solid(7)`, and the second entry of
an enum, that returns its case 2, `Paint.Striped(listOf(1, 2))`:

```
> Invoke | Long 0 | Short -32768 | Short 1 | Int 7 | Int 1
< Executed | Long 0 | Short 2 | Int 2 | Int 1 | Int 2
```

The direct call of a function with a type parameter is one program for each type argument. So
`twice("x")` and `twice(Point(1, 2))` are two programs, each with the layout of its argument:

```
> Invoke | Long 0 | Short -32768 | String "x"
< Executed | Long 0 | String "x" | String "x"
> Invoke | Long 1 | Short -32767 | Int 1 | Int 2
< Executed | Long 1 | Int 1 | Int 2 | Int 1 | Int 2
```

A resource stays on the server, and crosses as the id that its session gave it. Closing it on
the client is an exchange of its own, whose id comes from the counter of the invocations. A call
that opens a resource, a call that reads it, then its close:

```
> Invoke | Long 0 | Short -32768 | String "board"
< Executed | Long 0 | Long 0
> Invoke | Long 1 | Short -32767 | Long 0
< Executed | Long 1 | Int 5
> Release | Long 2 | Long 0
< Released | Long 2
```

## Nullable values

A nullable builtin is a `Boolean`, then the value when it is `true`:

```
< Executed | Long 0 | Boolean true | String "1,2"
< Executed | Long 1 | Boolean false
```

A nullable model differs by its direction.

In an output, it is one `Boolean`, then its fields when it is `true`:

```
< Executed | Long 0 | Boolean true | Int 1 | Int 2
< Executed | Long 1 | Boolean false
```

In an input, each leaf of the model is written, present or not. A program holds each leaf of its
inputs in a variable of its own, and the variables exist whatever the model is. So the presence
comes first, as a `Boolean` that is `true` or `null`, and each field follows as a nullable value.
`Point(1, 2)`, then `null`, for a `Point?`:

```
> Invoke | Long 0 | Short -32768 | Boolean true | Boolean true | Boolean true | Int 1 |
    Boolean true | Int 2
> Invoke | Long 1 | Short -32768 | Boolean false | Boolean false | Boolean false
```

## Flows, collectors and callbacks

None of the three is a value among the inputs. Each is named by its place in the input.

**A flow that the client gives** is opened by the server when it starts to collect it. The
client then sends its elements, by the window that `StreamOpen` grants and that `StreamRequest`
renews. `client.total(flowOf(7))`:

```
> Invoke | Long 0 | Short -32768
< StreamOpen | Long 0 | Long 0 | Short 0 | Int 64 | Boolean false
> StreamElements | Long 0 | Long 0 | Int 1 | Int 7 | Byte 1
< StreamClose | Long 0 | Long 0
< Executed | Long 0 | Int 7
```

The elements of a flow may leave in several `StreamElements`. The last one tells that the flow
ended.

**A collector that the client gives** tells its capacity before the inputs. The server emits
into it, and the client tells what it took. `client.countTo(1, sink)`, with a capacity of 0, since
the collector is not buffered:

```
> Invoke | Long 0 | Short -32768 | Int 0 | Int 1
< CollectorEmit | Long 0 | Short 0 | Int 1 | Int 0
> CollectorAck | Long 0 | Short 0 | Int 1 | Boolean false
< Executed | Long 0
```

**A flow that a function returns** is a collector too. The direct call starts when its flow is
collected, and the server emits each element into the collector of the caller, whose capacity is
the window of the connection. `client.points(1)`, which emits `Point(3, 4)`:

```
> Invoke | Long 0 | Short -32768 | Int 64 | Int 1
< CollectorEmit | Long 0 | Short 0 | Int 1 | Int 3 | Int 4
< Executed | Long 0
```

**A flow that a program returns** has not run when the program ends. Its output is the closure
of the flow: where its producer starts in the program, and the locals and inputs that it reads.
Each captured value carries its type, since it crosses outside the layouts: a `Boolean` of presence,
a `Byte` for the type, then the value. Collecting the flow sends the closure back in a `Collect`,
which runs the producer:

```
> Invoke | Long 0 | Short -32768 | Int 5
< Executed | Long 0 | Boolean true | Int 1 | Int 0 | Int 1 | Short 0 | Boolean true | Byte 3 |
    Int 5 | Boolean false | Boolean false | Boolean false
> Collect | Long 1 | Short -32768 | Int 1 | Int 0 | Int 1 | Short 0 | Boolean true | Byte 3 |
    Int 5 | Boolean false | Boolean false | Boolean false | Int 1 | Int 1 | Byte 0 | Boolean false |
    Byte 3 | Int 0 | Short 0 | Int 64
< CollectorEmit | Long 1 | Short -1 | Int 1 | Int 5
< Executed | Long 1
```

The closure reads: the flow is present, its producer starts at instruction 1, it captures no
local and one input, the input 0, which is the `Int` 5 and is held by no shared variable. It has
no capacity of its own and widens no element.

The `Collect` adds the layouts of the elements: a table of one layout, which holds one leaf, a
value that is not nullable, of the type 3, `Int`, and no nested flow. Then come the place of the
layout of the elements in that table, 0, and the capacity of the collector, 64. The flow emits
into the collector -1, which no input holds.

**A callback of the client** is called by the server, which waits for its reply.
`client.ask("size") { it.length }`, whose function returns the reply plus one:

```
> Invoke | Long 0 | Short -32768 | String "size"
< CallbackCall | Long 0 | Short 0 | Long 0 | String "size"
> CallbackReply | Long 0 | Long 0 | Boolean true | Int 4
< Executed | Long 0 | Int 5
```

## Failures

A fault names its service and its place among the faults of that service, both as the client
declared them in its handshake. Its fields follow, each with its type, like a captured value. A
`Boolean` then tells whether a cause follows, in the same shape. `ShapeMissing("door")`, raised
at the frame 1 of the program:

```
> Invoke | Long 0 | Short -32768 | String "door"
< Failed | Long 0 | Int 1 | Int 1 | Short 1 | Short 0 | Boolean true | Byte 8 | String "door" |
    Boolean false
> Cancel | Long 0
```

The client sends a `Cancel` after any invocation that it leaves early, a failed one included. The
server ignores it for an invocation that already ended.

An `Echo` and an `Abort` of a program are one message each:

```
< Echo | Long 0 | String "doubling"
< Aborted | Long 0 | Int 3
```

## Things to know

- **A message cannot be read alone.** Its values carry no type and no name, so reading one takes
  the layouts of its program. A capture of the traffic is only numbers without them.
- **The numbers of the cases and of the faults are those of the client.** Two clients built from
  two versions of a service may number the same case differently. The server translates for
  each session.
- **A nullable model costs more in an input than in an output.** An absent one still sends one
  `Boolean` per leaf in an input, and a single one in an output.
- **The listings follow the memory transport.** Another transport carries the same values in the
  same order. Only the bytes differ.
