package remex.server.service

import remex.annotation.RemexGeneratedApi

/**
 * Registers the services of a server environment.
 */
@RemexGeneratedApi
public interface ServerServiceRegistrar<out M> {

    /**
     * Registers the service of [id]. Each session gets its instance from [provide], given the
     * metadata of its connection.
     */
    public fun <Service> register(
        id: String,
        provide: (metadata: M) -> Service,
        definition: ServerServiceDefinition<Service>
    )
}

/**
 * Returns the default of a service parameter of a generated environment: one instance that every
 * session shares.
 */
@RemexGeneratedApi
public fun <M, Service> sharedService(service: Service): (metadata: M) -> Service = { service }
