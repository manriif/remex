package remex.client

import kotlin.coroutines.CoroutineContext
import remex.client.program.ProgramFactory
import remex.client.service.ServiceContainer
import remex.transport.ClientTransport
import remex.utils.concurrent.DefaultDispatcher

/**
 * A Remex client, which calls the services of a server directly or through programs.
 *
 * Create one with the companion of a client environment and a transport, like
 * `RemexClient(AppClientEnvironment(), transport)`. Closing it closes its connection.
 *
 * @param Services the services of its environment
 */
public interface RemexClient<Services> :
    ServiceContainer<Services>,
    AutoCloseable {

    /**
     * The factory of the programs of this client.
     */
    public val programs: ProgramFactory<Services>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

/**
 * Creates a client of the services of an environment, which connects to its server through
 * [transport].
 *
 * @param environment the client environment, like `AppClientEnvironment()`
 * @param coroutineContext the context of the sessions of the client
 */
public fun <Services> RemexClient(
    environment: ClientEnvironmentFactory<Services>,
    transport: ClientTransport,
    coroutineContext: CoroutineContext = DefaultDispatcher
): RemexClient<Services> = RemexClientImpl(
    environment = environment,
    transport = transport,
    coroutineContext = coroutineContext
)