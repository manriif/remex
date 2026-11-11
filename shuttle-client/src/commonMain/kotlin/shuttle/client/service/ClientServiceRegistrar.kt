package shuttle.client.service

import shuttle.annotation.ShuttleGeneratedApi

@ShuttleGeneratedApi
public interface ClientServiceRegistrar {

    public fun <Service, Stub> register(
        id: String,
        service: Service,
        factory: ClientServiceFactory<Service, Stub>
    ): Stub
}