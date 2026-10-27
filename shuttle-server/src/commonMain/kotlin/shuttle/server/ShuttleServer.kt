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
    environment: ServerEnvironment,
    transport: ServerTransport,
    coroutineContext: CoroutineContext = Dispatchers.Default
): ShuttleServer = ShuttleServerImpl(environment, transport, coroutineContext)