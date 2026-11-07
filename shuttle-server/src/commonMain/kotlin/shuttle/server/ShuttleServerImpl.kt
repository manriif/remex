package shuttle.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import shuttle.server.resource.ResourceCounter
import shuttle.server.service.BuiltinServices
import shuttle.server.service.ServerServiceRegistrarImpl.Companion.install
import shuttle.server.session.ServerSession
import shuttle.transport.Connection
import shuttle.transport.ServerTransport
import shuttle.utils.closeable.AtomicCloseableScope
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException

internal class ShuttleServerImpl(
    factory: ServerEnvironmentFactory,
    transport: ServerTransport,
    coroutineContext: CoroutineContext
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

    // A lost connection or a protocol violation ends the session and closes the connection.
    // The client sees the connection close.
    private suspend fun serve(connection: Connection) {
        try {
            ServerSession.open(connection, services, counter)?.run()
        } catch (cause: CancellationException) {
            throw cause
        } catch (_: Exception) {
            // TODO log this
        } finally {
            connection.close()
        }
    }
}