package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi

// Implemented by the generated companion of a server service.
// It registers the entries of the service once, each taking the instance its session bound.
@ShuttleGeneratedApi
public interface ServerServiceFactory<Service> {

    public fun install(registrars: ServerServiceRegistrars<Service>)
}
