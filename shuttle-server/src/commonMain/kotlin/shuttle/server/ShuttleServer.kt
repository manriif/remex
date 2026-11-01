package shuttle.server

import kotlinx.coroutines.Dispatchers
import shuttle.transport.ServerTransport
import kotlin.coroutines.CoroutineContext

// Serves every connection of the transport until closed.
public interface ShuttleServer : AutoCloseable

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun ShuttleServer(
    factory: ServerEnvironmentFactory,
    transport: ServerTransport,
    coroutineContext: CoroutineContext = Dispatchers.Default
): ShuttleServer = ShuttleServerImpl(factory, transport, coroutineContext)