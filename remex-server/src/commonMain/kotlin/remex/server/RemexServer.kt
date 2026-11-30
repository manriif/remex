package remex.server

import kotlinx.coroutines.CoroutineDispatcher
import remex.server.interpreter.DefaultBlockingDispatcher
import remex.transport.ServerTransport
import remex.utils.concurrent.DefaultDispatcher
import kotlin.coroutines.CoroutineContext

/**
 * A Remex server, which serves every connection of its transport until it is closed.
 *
 * Closing it cancels its sessions, and each session closes the resources that its client held.
 * Create one with [local] or [remote].
 */
public interface RemexServer : AutoCloseable {

    /**
     * Suspends until the server ended: every session ended and the resources of its clients are
     * closed. Like `Job.join`, it waits for a server that still serves until something closes it.
     */
    public suspend fun join()

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        /**
         * Creates a server that trusts its clients, like those of the same application or of its
         * worker. It sets them no limits, and serves at once.
         *
         * @param environment the server environment, like `AppServerEnvironment()`
         * @param transport the transport that brings the connections
         * @param coroutineContext the context of the sessions. By default, it is
         * `Dispatchers.Default`, or on the web a dispatcher that waits for no timer between its
         * turns of the event loop.
         * @param blockingDispatcher the dispatcher of the blocking functions. By default, it is
         * `Dispatchers.IO`. JS and Wasm have no threads, so they run blocking functions in place.
         * @param observer what the server tells about its sessions, for logs or metrics
         */
        public fun <M> local(
            environment: ServerEnvironmentDefinition<M>,
            transport: ServerTransport<M>,
            coroutineContext: CoroutineContext = DefaultDispatcher,
            blockingDispatcher: CoroutineDispatcher = DefaultBlockingDispatcher,
            observer: ServerObserver<M>? = null
        ): RemexServer = RemexServerImpl(
            environment = environment,
            transport = transport,
            coroutineContext = coroutineContext,
            limits = { ServerLimits.Unlimited },
            blockingDispatcher = blockingDispatcher,
            observer = observer
        )

        /**
         * Creates a server for clients that it does not trust, like over a network. Each session
         * gets the limits of its connection. The server serves at once.
         *
         * @param environment the server environment, like `AppServerEnvironment()`
         * @param transport the transport that brings the connections
         * @param limits the limits of the session of a connection, given its metadata
         * @param coroutineContext the context of the sessions, as for [local]
         * @param blockingDispatcher the dispatcher of the blocking functions, as for [local]
         * @param observer what the server tells about its sessions, for logs or metrics
         */
        public fun <M> remote(
            environment: ServerEnvironmentDefinition<M>,
            transport: ServerTransport<M>,
            limits: (metadata: M) -> ServerLimits = { ServerLimits() },
            coroutineContext: CoroutineContext = DefaultDispatcher,
            blockingDispatcher: CoroutineDispatcher = DefaultBlockingDispatcher,
            observer: ServerObserver<M>? = null
        ): RemexServer = RemexServerImpl(
            environment = environment,
            transport = transport,
            coroutineContext = coroutineContext,
            limits = limits,
            blockingDispatcher = blockingDispatcher,
            observer = observer
        )
    }
}
