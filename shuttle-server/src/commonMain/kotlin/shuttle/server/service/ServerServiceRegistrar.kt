package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi

@ShuttleGeneratedApi
public interface ServerServiceRegistrar {

    public fun <Service> install(
        id: String,
        service: Service,
        factory: ServerServiceFactory<Service>
    )
}
