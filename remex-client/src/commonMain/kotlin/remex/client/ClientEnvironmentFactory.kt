package remex.client

import remex.client.service.ClientServiceRegistrar

/**
 * Creates the client services of an environment, for [RemexClient].
 *
 * The compiler plugin gives each `@ClientEnvironment` interface a companion that returns one, with
 * a parameter per client service, like `AppClientEnvironment()`. Pass that to [RemexClient] rather
 * than implementing this interface.
 *
 * @param Services the services of the environment
 */
public fun interface ClientEnvironmentFactory<Services> {

    /**
     * Registers each client service of the environment, and returns the services. The client calls
     * it once, when it is created.
     */
    public fun ClientServiceRegistrar.create(): Services
}
