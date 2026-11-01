package shuttle.client.service

import shuttle.annotation.ShuttleGeneratedApi

@ShuttleGeneratedApi
public interface ClientServiceRegistrar {

    public fun <Service> register(
        id: String,
        factory: ClientServiceFactory<Service>
    ): Service
}