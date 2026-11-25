package remex.client.service

import remex.annotation.RemexGeneratedApi

@RemexGeneratedApi
public interface ClientServiceRegistrar {

    public fun <Service, Stub> register(
        id: String,
        service: Service,
        factory: ClientServiceFactory<Service, Stub>
    ): Stub
}