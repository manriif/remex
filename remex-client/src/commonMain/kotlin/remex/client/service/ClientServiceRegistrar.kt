package remex.client.service

import remex.annotation.RemexGeneratedApi

/**
 * Registers the client services of an environment.
 */
@RemexGeneratedApi
public interface ClientServiceRegistrar {

    /**
     * Registers the client [service] of [id], and returns the stub that its generated API calls.
     */
    public fun <Service, Stub> register(
        id: String,
        service: Service,
        factory: ClientStubFactory<Service, Stub>
    ): Stub
}