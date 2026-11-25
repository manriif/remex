package remex.client

import kotlin.coroutines.CoroutineContext
import remex.client.program.ProgramFactory
import remex.client.service.ServiceContainer
import remex.transport.ClientTransport
import remex.utils.concurrent.DefaultDispatcher

public interface RemexClient<Services> :
    ServiceContainer<Services>,
    AutoCloseable {

    public val programs: ProgramFactory<Services>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun <Services> RemexClient(
    factory: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext = DefaultDispatcher
): RemexClient<Services> = RemexClientImpl(
    factory = factory,
    transport = transport,
    coroutineContext = coroutineContext
)