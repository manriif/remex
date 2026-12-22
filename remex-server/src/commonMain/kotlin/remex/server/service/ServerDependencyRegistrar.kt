package remex.server.service

import remex.annotation.RemexGeneratedApi

/**
 * Registers the services that a service depends on. A function of the service may fail with a
 * fault of one of them, so the server tries their faults after those of the service itself.
 */
@RemexGeneratedApi
public interface ServerDependencyRegistrar {

    /**
     * Registers the service of [id] as a dependency of the service.
     */
    public fun register(id: String)
}
