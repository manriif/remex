package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.transport.Connection

// Each session gets its instance of a service from provide, given its connection.
@ShuttleGeneratedApi
public interface ServerServiceRegistrar<out C : Connection> {

    public fun <Service> install(
        id: String,
        provide: (connection: C) -> Service,
        factory: ServerServiceFactory<Service>
    )
}

// The default of a service parameter of a generated environment: one instance every session
// shares.
@ShuttleGeneratedApi
public fun <C : Connection, Service> sharedService(service: Service): (connection: C) -> Service =
    { service }
