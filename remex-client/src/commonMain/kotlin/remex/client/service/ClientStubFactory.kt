package remex.client.service

import remex.annotation.RemexGeneratedApi

/**
 * Creates the stub of a client service instance, which holds its registered functions and faults.
 */
@RemexGeneratedApi
public interface ClientStubFactory<Service, Stub> {

    /**
     * Creates the stub of [service], with the [registrars] of its functions, faults and composites.
     */
    public fun create(service: Service, registrars: ClientEntryRegistrars): Stub
}
