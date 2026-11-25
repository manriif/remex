package remex.server

import kotlinx.coroutines.CoroutineDispatcher
import remex.server.interpreter.DefaultBlockingDispatcher
import remex.transport.Connection
import remex.transport.ServerTransport
import remex.utils.concurrent.DefaultDispatcher
import kotlin.coroutines.CoroutineContext

// Serves every connection of the transport until closed. Closing it cancels its sessions, each
// closing the resources its client held.
public interface RemexServer : AutoCloseable {

    // Suspends until the server ended: every session ended and the resources of its clients
    // closed. Like Job.join, it waits for a server still serving until something closes it.
    public suspend fun join()

    public companion object {

        // A server trusting its clients, like those of the same app or of its worker. It sets
        // them no limits.
        public fun <C : Connection> local(
            factory: ServerEnvironmentFactory<C>,
            transport: ServerTransport<C>,
            coroutineContext: CoroutineContext = DefaultDispatcher,
            blockingDispatcher: CoroutineDispatcher = DefaultBlockingDispatcher,
            observer: ServerObserver<C> = object : ServerObserver<C> {}
        ): RemexServer = RemexServerImpl(
            factory = factory,
            transport = transport,
            coroutineContext = coroutineContext,
            limits = { ServerLimits.Unlimited },
            blockingDispatcher = blockingDispatcher,
            observer = observer
        )

        // A server for clients it does not trust, like over a network. Each session gets the
        // limits of its connection.
        public fun <C : Connection> remote(
            factory: ServerEnvironmentFactory<C>,
            transport: ServerTransport<C>,
            limits: (connection: C) -> ServerLimits = { ServerLimits() },
            coroutineContext: CoroutineContext = DefaultDispatcher,
            blockingDispatcher: CoroutineDispatcher = DefaultBlockingDispatcher,
            observer: ServerObserver<C> = object : ServerObserver<C> {}
        ): RemexServer = RemexServerImpl(
            factory = factory,
            transport = transport,
            coroutineContext = coroutineContext,
            limits = limits,
            blockingDispatcher = blockingDispatcher,
            observer = observer
        )
    }
}
