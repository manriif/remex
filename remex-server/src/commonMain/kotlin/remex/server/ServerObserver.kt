package remex.server

import remex.LimitExceededException
import kotlin.time.Duration

/**
 * Receives what a server tells its owner, for logs, metrics or traces. Remex logs nothing by
 * itself. Each function does nothing unless it is overridden.
 *
 * ```kotlin
 * val observer = object : ServerObserver<Unit> {
 *
 *     override fun completed(
 *         metadata: Unit,
 *         session: Long,
 *         invocation: Long,
 *         duration: Duration,
 *         cause: Throwable?
 *     ) {
 *         println("Invocation $invocation of session $session took $duration")
 *     }
 * }
 *
 * val server = RemexServer.local(AppServerEnvironment(), transport, observer = observer)
 * ```
 *
 * The ids of a session and of its invocations are those that the calls of the client show. The
 * server calls these functions from its own threads, so an observer returns fast.
 *
 * @param M the type of the metadata of the connections
 */
public interface ServerObserver<in M> {

    /**
     * Called when a client opened a session, once its handshake passed.
     */
    public fun opened(metadata: M, session: Long) {}

    /**
     * Called when a connection ended, and its session with it if it had one.
     *
     * @param session the id of its session, or `null` when the connection ended before a session
     * opened
     * @param cause the failure that ended the connection, like a client that broke the protocol
     * or installed more programs than allowed, or `null` when either side closed it
     */
    public fun closed(metadata: M, session: Long?, cause: Throwable?) {}

    /**
     * Called when a session starts an invocation.
     */
    public fun invoked(metadata: M, session: Long, invocation: Long) {}

    /**
     * Called when an invocation ended.
     *
     * @param duration how long the invocation ran
     * @param cause what the invocation failed with, like a [LimitExceededException], or `null`
     * when it succeeded
     */
    public fun completed(
        metadata: M,
        session: Long,
        invocation: Long,
        duration: Duration,
        cause: Throwable?
    ) {}

    /**
     * Called when a resource still refuses to close at the end of its session.
     *
     * While a resource refuses, Remex tries again whenever the session closes another resource,
     * until the session ends. A client or a program that closes a resource itself also gets the
     * failure of that close.
     *
     * @param resource the object that the server keeps, an [AutoCloseable] or a
     * [SuspendCloseable]
     */
    public fun closeFailed(resource: Any, cause: Throwable) {}
}
