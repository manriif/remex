package shuttle.server

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import shuttle.server.resource.ResourceCounter
import shuttle.server.service.ServerServiceRegistrarImpl.Companion.install
import shuttle.server.session.ServerSession
import shuttle.server.stdlib.BuiltinServices
import shuttle.transport.Connection
import shuttle.transport.ConnectionClosedException
import shuttle.transport.ServerTransport
import shuttle.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

internal class ShuttleServerImpl(
    factory: ServerEnvironmentFactory,
    transport: ServerTransport,
    coroutineContext: CoroutineContext,
    private val options: ServerOptions
) : ShuttleServer,
    AtomicCloseableScope() {

    private val coroutineScope = CoroutineScope(coroutineContext + SupervisorJob())
    private val services = factory.install(BuiltinServices.toMutableMap())
    private val counter = ResourceCounter()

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
    // protocol, ends it too and reaches onSessionFailure. The client sees the connection close.
    private suspend fun serve(connection: Connection) {
        try {
            ServerSession.open(connection, services, counter, options)?.run()
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: Exception) {
            if (cause !is ConnectionClosedException) {
                options.onSessionFailure(cause)
            }
        } finally {
            connection.close()
        }
    }
}

// What the server passes on to each of its sessions.
internal class ServerOptions(
    val blockingDispatcher: CoroutineDispatcher,
    val onCloseFailure: (resource: AutoCloseable, cause: Throwable) -> Unit,
    val onSessionFailure: (cause: Throwable) -> Unit
)
