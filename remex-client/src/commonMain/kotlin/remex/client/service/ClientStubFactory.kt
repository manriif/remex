package remex.client.service

import remex.annotation.RemexGeneratedApi

/**
 * Creates the stub of a client service, which holds its registered functions and faults, and which
 * its generated API calls. The compiler plugin generates one for each client service.
 */
@RemexGeneratedApi
public interface ClientStubFactory<Service, Stub> {

    /**
     * Creates the stub of [service], with the [registrars] of its functions, faults and composites.
     */
    public fun create(service: Service, registrars: ClientEntryRegistrars): Stub
}
