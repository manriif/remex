package remex.client

import kotlin.coroutines.CoroutineContext
import remex.client.program.ProgramFactory
import remex.client.service.ServiceContainer
import remex.transport.ClientTransport
import remex.utils.concurrent.DefaultDispatcher

/**
 * A Remex client, which calls the services of a server, directly or through programs.
 *
 * A direct call, like `client.search("kotlin")`, runs one function of a service in one round trip.
 * The compiler plugin generates the direct calls of each service as extensions of the client. A
 * program, created with [programs], runs many statements on the server in one round trip.
 *
 * ```kotlin
 * val client = RemexClient(AppClientEnvironment(), transport)
 *
 * // A direct call
 * val notes = client.search("kotlin")
 *
 * // A program
 * val purge by client.programs.creating(String.adapter, Int.adapter) { query ->
 *     var deleted by 0
 *
 *     For(Search(query)) { _, note ->
 *         Delete(note.Id)
 *         deleted += Literal(1)
 *     }
 *
 *     deleted
 * }
 *
 * val deleted = purge("draft")
 * ```
 *
 * Several calls can run at once. Closing the client closes its connection, which ends the calls in
 * progress.
 *
 * @param Services the services of its environment
 */
public interface RemexClient<Services> :
    ServiceContainer<Services>,
    AutoCloseable {

    /**
     * Creates the programs of this client, as the delegates of `val`s, like
     * `val purge by client.programs.creating(...) { ... }`.
     */
    public val programs: ProgramFactory<Services>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

/**
 * Creates a client of the services of [environment], which reaches its server through
 * [transport].
 *
 * The client connects at its first call, not when it is created.
 *
 * @param environment the client environment, like `AppClientEnvironment()`, which the compiler
 * plugin generates for an `@ClientEnvironment` interface
 * @param transport the connection to the server, like a `MemoryTransport` in the same process
 * @param coroutineContext the context that runs the connection and the calls started with `call`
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
