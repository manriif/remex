package shuttle.server

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import shuttle.server.resource.ResourceCounter
import shuttle.server.service.ServerServiceRegistrarImpl.Companion.entries
import shuttle.server.service.ServiceEntry
import shuttle.server.session.ProgramCache
import shuttle.server.session.ServerSession
import shuttle.server.session.SessionEvents
import shuttle.server.session.SessionOptions
import shuttle.server.stdlib.StdlibServer
import shuttle.server.stdlib.StdlibServerService
import shuttle.stdlib.STDLIB_SERVICE
import shuttle.transport.Connection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.ServerTransport
import shuttle.utils.closeable.AtomicCloseableScope
import shuttle.utils.concurrent.DefaultDispatcher
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration

internal class ShuttleServerImpl<C : Connection>(
    factory: ServerEnvironmentFactory<C>,
    transport: ServerTransport<C>,
    coroutineContext: CoroutineContext,
    private val limits: (connection: C) -> ServerLimits,
    private val blockingDispatcher: CoroutineDispatcher,
    private val observer: ServerObserver<C>
) : ShuttleServer,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())

    private val dispatcher =
        coroutineContext[ContinuationInterceptor] as? CoroutineDispatcher ?: DefaultDispatcher
    private val services = factory.entries()
    private val counter = ResourceCounter()
    private val programs = ProgramCache(PROGRAM_CACHE_BYTES)

    init {
        coroutineScope.launch {
            transport.connections.collect { connection ->
                coroutineScope.launch { serve(connection) }
            }
        }
    }

    override fun onClose() {
        coroutineScope.cancel("Server is closed")
    }

    override suspend fun join() = coroutineScope.coroutineContext.job.join()

    // A closed connection ends the session quietly. A failure, like a client breaking the
    // protocol, ends it too and reaches the observer. The client sees the connection close.
    private suspend fun serve(connection: C) {
        var cause: Throwable? = null

        try {
            val options = options(connection)
            ServerSession.open(connection, entries(options), counter, options)?.run()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            cause = failure.takeUnless { it is ConnectionClosedException }
        } finally {
            connection.close()
            observer.closed(connection, cause)
        }
    }

    // The services of the environment, then the stdlib service, which knows the limits of the
    // session.
    private fun entries(options: SessionOptions): Map<String, ServiceEntry<C, *>> {
        val stdlib = ServiceEntry<C, StdlibServerService>(StdlibServer) {
            StdlibServerService(options.limits)
        }

        return services + (STDLIB_SERVICE to stdlib)
    }

    private fun options(connection: C) = SessionOptions(
        limits = limits(connection),
        dispatcher = dispatcher,
        blockingDispatcher = blockingDispatcher,
        programs = programs,
        onCloseFailure = observer::closeFailed,
        events = object : SessionEvents {

            override fun opened(session: Long) = observer.opened(connection, session)

            override fun invoked(session: Long, invocation: Long) =
                observer.invoked(connection, session, invocation)

            override fun completed(
                session: Long,
                invocation: Long,
                duration: Duration,
                cause: Throwable?
            ) = observer.completed(connection, session, invocation, duration, cause)
        }
    )
}

// How much the binaries a server keeps across its sessions weigh.
private const val PROGRAM_CACHE_BYTES = 64L * 1024 * 1024
