package shuttle.server

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import shuttle.server.interpreter.DefaultBlockingDispatcher
import shuttle.transport.ServerTransport
import kotlin.coroutines.CoroutineContext

// Serves every connection of the transport until closed.
public interface ShuttleServer : AutoCloseable

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

// A resource Shuttle closes on its own, once nothing reaches it, is tried again while it refuses,
// whenever its session closes another resource, until the session ends. One still refusing then
// reaches onCloseFailure. A program closing a resource gets the failure itself.
// A session failing, like on a client breaking the protocol, reaches onSessionFailure. A client
// closing its connection ends its session quietly.
public fun ShuttleServer(
    factory: ServerEnvironmentFactory,
    transport: ServerTransport,
    coroutineContext: CoroutineContext = Dispatchers.Default,
    blockingDispatcher: CoroutineDispatcher = DefaultBlockingDispatcher,
    onCloseFailure: (resource: AutoCloseable, cause: Throwable) -> Unit = { _, _ -> },
    onSessionFailure: (cause: Throwable) -> Unit = {}
): ShuttleServer = ShuttleServerImpl(
    factory = factory,
    transport = transport,
    coroutineContext = coroutineContext,
    options = ServerOptions(blockingDispatcher, onCloseFailure, onSessionFailure)
)