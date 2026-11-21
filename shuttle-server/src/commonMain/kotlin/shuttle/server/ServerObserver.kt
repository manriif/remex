package shuttle.server

import shuttle.transport.Connection
import kotlin.time.Duration

// What a server tells its owner, for logs, metrics or traces. Shuttle logs nothing by itself.
// The ids of a session and of its invocations are those the calls of the client show.
public interface ServerObserver<in C : Connection> {

    // A client opened a session, once its handshake passed.
    public fun opened(connection: C, session: Long) {}

    // A connection ended, with its session if it had one. The cause is a failure, like a client
    // breaking the protocol or installing more programs than allowed. A connection either side
    // closed has none.
    public fun closed(connection: C, cause: Throwable?) {}

    public fun invoked(connection: C, session: Long, invocation: Long) {}

    // The cause is what the invocation failed with, like a LimitExceededException.
    public fun completed(
        connection: C,
        session: Long,
        invocation: Long,
        duration: Duration,
        cause: Throwable?
    ) {}

    // A resource Shuttle closes on its own, once nothing reaches it, is tried again while it
    // refuses, whenever its session closes another resource, until the session ends. One still
    // refusing then comes here. A program closing a resource gets the failure itself.
    public fun closeFailed(resource: AutoCloseable, cause: Throwable) {}
}
