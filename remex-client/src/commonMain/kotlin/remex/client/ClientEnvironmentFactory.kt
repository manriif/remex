package remex.client

import remex.client.service.ClientServiceRegistrar

/**
 * Creates the client services of an environment. The companion of each client environment
 * returns one, like `AppClientEnvironment()`.
 *
 * @param Services the services of the environment
 */
public fun interface ClientEnvironmentFactory<Services> {

    /**
     * Registers each client service of the environment, and returns the services.
     */
    public fun ClientServiceRegistrar.create(): Services
}
