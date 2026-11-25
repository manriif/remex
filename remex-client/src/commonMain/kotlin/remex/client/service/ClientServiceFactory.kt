package remex.client.service

import remex.annotation.RemexGeneratedApi

// Creates the stub of a client service instance, which holds its registered functions and faults.
@RemexGeneratedApi
public interface ClientServiceFactory<Service, Stub> {

    public fun create(service: Service, registrars: ClientServiceRegistrars): Stub
}
