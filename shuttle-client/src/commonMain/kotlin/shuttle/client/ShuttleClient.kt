package shuttle.client

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import shuttle.client.program.ProgramFactory
import shuttle.client.service.ServiceContainer
import shuttle.transport.ClientTransport

public interface ShuttleClient<Services> :
    ServiceContainer<Services>,
    AutoCloseable {

    public val programs: ProgramFactory<Services>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Services> ShuttleClient(
    factory: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext = Dispatchers.Default
): ShuttleClient<Services> = ShuttleClientImpl(
    factory = factory,
    transport = transport,
    coroutineContext = coroutineContext
)