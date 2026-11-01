package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi

// Implemented by the generated companion of a server service.
// It registers the entries of the service, bound to the given instance.
@ShuttleGeneratedApi
public interface ServerServiceFactory<Service> {

    public fun install(registrars: ServerServiceRegistrars, service: Service)
}
