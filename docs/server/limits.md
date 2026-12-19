# Limits

What a remote server counts for each session, what happens to a program that goes over, and how
to set each limit. [Server](../server.md#local-or-remote) tells when a server needs limits, and
[Failures](../programs/failures.md) what the client gets.

A program is code that its client chooses. A remote server cannot read it to tell whether it is
safe, so it counts what the program takes while it runs, and stops it past a limit. A local
server counts nothing.

## Table of contents

- [Setting the limits](#setting-the-limits)
- [Going over a limit](#going-over-a-limit)
- [What each limit counts](#what-each-limit-counts)
- [The cost of counting](#the-cost-of-counting)
- [Things to know](#things-to-know)

## Setting the limits

`RemexServer.remote` takes a function that gives the limits of a connection, from its metadata:

```kotlin
val server = RemexServer.remote(
    environment = AppServerEnvironment { user -> UserNotesServerService(user) },
    transport = transport,
    limits = { user ->
        if (user.paid) ServerLimits(instructions = 50_000_000) else ServerLimits()
    }
)
```

`ServerLimits()` gives every limit its default. Each parameter changes one of them:

| Limit | Default | What it counts |
|---|---:|---|
| `programs` | 256 | The programs that a session installs |
| `invocations` | 64 | The invocations that a session runs at once |
| `instructions` | 10,000,000 | The instructions that an invocation runs |
| `depth` | 64 | The lambdas and the tasks that run one inside another |
| `collectionSize` | 1,000,000 | The elements of a collection that a program builds, or the bytes of a byte array |
| `stringLength` | 10,000,000 | The characters of a string that a program builds |
| `memory` | 256 MiB | The bytes that the values of an invocation hold, as an estimate |
| `flowBuffer` | 4,096 | The elements that a flow runs ahead of its collection |
| `timeout` | None | How long an invocation runs |

## Going over a limit

An invocation that goes over a limit fails with a `LimitExceededException`, which names the limit:

```kotlin
try {
    endless()
} catch (exception: LimitExceededException) {
    // "instructions"
    println(exception.limit)
}
```

The program cannot catch it, and its session goes on: the next invocation starts with its limits
whole. A session that installs more programs than `programs` allows is closed instead, since no
invocation is there to fail.

## What each limit counts

**`instructions`** counts the steps of a program, not its time. Each instruction of the bytecode
spends one. An instruction that goes through many elements, like a sort, a sum or a search in a
list, spends one per element. Building a value spends one per 64 bytes of it. A regex and a long
search in a string spend as they read their text, so a pattern that backtracks stops like a loop.

Each flow element that an invocation exchanges with its client gives it its instructions back.
So a subscription that forwards elements for days goes on, while a loop that runs away stops.

**`memory`** estimates what an invocation holds: the collections, the strings, the byte arrays,
the tasks and the frames that its program creates, each by its size on a 64-bit JVM. The
invocation adds up what it creates. Once the sum passes the budget, it measures what it still
holds, so the values that it dropped stop counting. It fails if it holds more than the budget, and
goes on otherwise. The elements that a client flow sends ahead count too, so a program that reads
them slowly fails before they fill the server.

**`timeout`** stops an invocation that runs too long, between two instructions.

**`programs`** bounds how many programs a session holds. Each one is at most as large as the
largest message of the transport, like the `maxMessageSize` of Ktor.

## The cost of counting

A remote server pays for this counting at each value that a program creates, and its regexes read
their text a little slower. A local server, which has no limit, pays for neither.

## Things to know

- **The limits count and estimate. They do not prove.** `memory` is an estimate, and an
  invocation measures what it holds only after it created a quarter of the budget more. So it may
  hold up to a quarter more than `memory` before it fails, and a session up to `invocations`
  times that. Size the server for that total.
- **A service function limits itself.** The limits count what a program does, not what a function
  of a service allocates on its own, like a buffer. A function that returns a collection is
  counted when the program reads the elements, and not at all for those that the program only
  hands on to its client. Bound what a function takes from its arguments.
- **An invocation that exchanges flow elements forever runs forever**, as a subscription does. Set
  a `timeout` when no invocation should last.
- **A regex runs to its end on JS.** The JVM, Native and Wasm read the text of a regex through
  the instruction budget, which stops a pattern that backtracks. JS hands the text whole to its
  own engine, and `timeout` stops an invocation only between two instructions. A pattern can then
  run for hours on a short text. Run a remote server that takes patterns from clients that it
  does not trust on another platform.
- **The limits bound a session, not the server.** Remex limits neither the number of connections
  nor the number of sessions, as [Server](../server.md#things-to-know) tells.
