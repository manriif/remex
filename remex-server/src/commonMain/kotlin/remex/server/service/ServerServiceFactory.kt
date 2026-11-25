package remex.server.service

import remex.annotation.RemexGeneratedApi

// Implemented by the generated companion of a server service.
// It registers the entries of the service once, each taking the instance its session bound.
@RemexGeneratedApi
public interface ServerServiceFactory<Service> {

    public fun install(registrars: ServerServiceRegistrars<Service>)
}
