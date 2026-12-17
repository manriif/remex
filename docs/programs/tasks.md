# Tasks

How a program runs several things at once on the server: `Launch`, `Async`, `Mutex`, and the
functions that take time. [Control flow](control-flow.md) tells about the statements that run one
after the other, and [The server side](../services/server-side.md#where-a-function-runs) where the
functions that a task calls run.

A program runs tasks like Kotlin runs coroutines. A task is a block of the program that the
server runs beside the others, under the structured concurrency of its program: the program ends
once all its tasks ended, and cancelling it cancels them.

| In Kotlin | In a program |
|---|---|
| `launch { }` | `Launch { }` |
| `async { }`, `await()` | `Async { }`, `Await()` |
| `job.join()`, `job.cancel()` | `job.Join()`, `job.Cancel()`, `job.CancelAndJoin()` |
| `Mutex()`, `withLock { }` | `Mutex()`, `WithLock { }` |
| `delay(duration)` | `Delay(duration)` |
| `withTimeoutOrNull(duration) { }` | `WithTimeoutOrNull(duration) { }` |
| `measureTime { }`, `measureTimedValue { }` | `MeasureTime { }`, `MeasureTimedValue { }` |

## Table of contents

- [Starting tasks](#starting-tasks)
- [Sharing state](#sharing-state)
- [Time](#time)
- [Failures](#failures)
- [Things to know](#things-to-know)

## Starting tasks

```kotlin
val summed by client.programs.creating(Int.adapter, Int.adapter) { value ->
    var total by 0
    val mutex by Mutex()

    // Starts a task, and goes on
    val adding by Launch {
        For(Literal(1)..Literal(3)) { _, number ->
            mutex.WithLock {
                total += Slow(number)
            }
        }
    }

    // Starts a task that gives a value
    val doubled by Async { Slow(value) * Literal(2) }

    // Waits for the first task
    adding.Join()

    // Waits for the value of the second one
    total + doubled.Await()
}
```

`Launch` gives a job, and `Async` a value to come, which `Await()` reads. The last expression of
an `Async` is its value. Both tasks above call `Slow`, a suspend function of the service: while
one waits for it, the other runs.

A variable holds a job or a value to come like any other value. It may start from `Null` and take
its task later, like Kotlin's `var doubling: Deferred<Int>? = null`:

```kotlin
var doubling: OptionalReference<DeferredReference<IntReference>> by Null

If(value GreaterThan Literal(0)) {
    doubling = Optional(Async { Slow(value) * Literal(2) })
}

// The value of the task when it started, zero otherwise
val doubled by doubling.Let { it.Await() } OrElse Literal(0)
```

A `JobReference` and a `MutexReference` start from `Null` the same way.

## Sharing state

The tasks of a program run on one thread, in turns, like coroutines on a single thread. Two tasks
never run at the same instant, so a plain `total += Literal(1)` is safe.

A task gives its turn where it suspends: at a suspend function of a service, a `Delay`, an
`Await()`, or the next element of a flow. A change made of several steps across such a point may
be cut in two by another task. A `Mutex` keeps the others out until the change is complete:

```kotlin
mutex.WithLock {
    // No other task changes total between the read and the write
    total += Slow(number)
}
```

## Time

```kotlin
// Suspends the task
Delay(Literal(2.seconds))

// Gives null when the time runs out first, and cancels the block
val count by WithTimeoutOrNull(Literal(5.seconds)) {
    Search(query).Size
} OrElse Literal(0)

// Tells how long a block took
val elapsed by MeasureTime {
    Search(query)
}
```

Durations are values of Kotlin's `Duration`, created with `Literal`, as [The standard
library](standard-library.md) shows.

## Failures

A task that fails cancels its whole program, like a coroutine cancels its scope. The client gets
the failure of the task.

`Launch(supervised = true)` and `Async(supervised = true)` start a task whose failure stays its
own. The failure of a supervised `Launch` ends that task alone. The failure of a supervised
`Async` is thrown by its `Await()`, where a `Try` catches it.

## Things to know

- **Tasks do not run in parallel.** They share one thread, so two tasks that compute never go
  faster than one. Tasks pay off when they wait: for a suspend function, a
  [blocking function](../services/server-side.md#blocking-functions), a flow or a delay.
- **A function that is not suspend holds every task of its program.** While a plain function of a
  service runs, no other task takes its turn. Mark a function that blocks `@Blocking`, so the
  other tasks go on meanwhile.
- **A task cannot leave the loop around it.** `Break` and `Continue` of a loop are refused inside
  a task that the loop starts, and so is the element of a `For` over a flow. Hold what the task
  needs with `by` before starting it.
- **A value to come is passed with its exact type.** Kotlin lets a `Deferred<Int>` stand for a
  `Deferred<Int?>`, but a program cannot pass a `DeferredReference` so: its task returns the value
  as its own type lays it out. For the same reason, values to come of different types cannot
  share a list, which the compiler reports as `INCOMPATIBLE_DEFERREDS`. Give each `Async` the
  type of the place, as in `Async<OptionalReference<IntReference>> { count }`.
- **A program waits for its tasks.** A program whose last expression is reached still runs until
  its tasks ended. Cancel a task that would run forever with `Cancel()`.
- **A remote server counts tasks.** Tasks that start one inside another count against the
  `depth` [limit](../server/limits.md), and each one takes memory of its invocation.
