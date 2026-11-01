package shuttle.client.service

import shuttle.annotation.ShuttleGeneratedApi

@ShuttleGeneratedApi
public interface ClientServiceFactory<Service> {

    public fun create(registrars: ClientServiceRegistrars): Service
}