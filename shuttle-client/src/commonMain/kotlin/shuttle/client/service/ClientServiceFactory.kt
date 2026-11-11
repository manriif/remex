package shuttle.client.service

import shuttle.annotation.ShuttleGeneratedApi

// Creates the stub of a client service instance, which holds its registered functions and faults.
@ShuttleGeneratedApi
public interface ClientServiceFactory<Service, Stub> {

    public fun create(service: Service, registrars: ClientServiceRegistrars): Stub
}
