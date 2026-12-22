# The observer

How to log and measure what a server does, with a `ServerObserver`. [Server](../server.md) tells
how to create the server that takes it, and [Limits](limits.md) what stops an invocation.

Remex logs nothing by itself. A server tells its observer when a session opens, when an invocation
starts and ends, and when something fails, and the observer decides what to do with it.

## Writing an observer

`ServerObserver` is an interface whose functions all have an empty body, so an observer overrides
the ones that it needs:

```kotlin
val observer = object : ServerObserver<User> {

    override fun opened(metadata: User, session: Long) {
        logger.info("${metadata.name} opened session $session")
    }

    override fun completed(
        metadata: User,
        session: Long,
        invocation: Long,
        duration: Duration,
        cause: Throwable?
    ) {
        logger.info("${metadata.name} ran $invocation in $duration: ${cause?.message ?: "ok"}")
    }

    override fun closed(metadata: User, session: Long?, cause: Throwable?) {
        logger.info("${metadata.name} closed")
    }
}

val server = RemexServer.remote(
    environment = AppServerEnvironment { user -> UserNotesServerService(user) },
    transport = transport,
    observer = observer
)
```

`metadata` is that of the connection, as the [server
environment](services-per-connection.md#the-metadata) receives it. Its type is the type parameter
of the observer.

| Function | Called when |
|---|---|
| `opened(metadata, session)` | A client opened a session, once its handshake passed |
| `closed(metadata, session, cause)` | A connection ended. `session` is `null` when none opened. `cause` is `null` when either side closed it |
| `invoked(metadata, session, invocation)` | A session starts an invocation |
| `completed(metadata, session, invocation, duration, cause)` | An invocation ended. `cause` is its failure, like a `LimitExceededException`, or `null` |
| `closeFailed(resource, cause)` | A resource still refuses to close at the end of its session |

## Matching a client and its server

The numbers of a session and of an invocation are those of the `id` of the client's `Call`:

```kotlin
val call = purge.call("draft")
call.await()

// The same two numbers as in the log of the server
call.id?.let { id -> println("session ${id.session}, invocation ${id.invocation}") }
```

So a report of a client that gives both numbers leads to the lines of the server that served it.

## Things to know

- **The functions of an observer are called by the threads of the server.** A slow observer
  slows the session that calls it. Hand long work, like sending a metric over a network, to
  another coroutine.
- **`cause` holds the failure as the server saw it**, before it crossed as a fault. It is the
  exception that the service threw, with its stack trace on the server.
- **`closed` is called for every connection**, even one that never opened a session, like a client
  that the handshake refused.
- **`closeFailed` is the last word about a resource.** While its session lives, Remex tries to
  close a refusing resource again each time the session closes another one. The observer hears
  about the ones that still refuse when the session ends, which is the place to log a leak. A
  client or a program that closed the resource itself got the failure of that close already.
