package shuttle.server

import shuttle.server.service.ServerServiceRegistrar
import shuttle.transport.Connection

// Implemented by the generated companion of a server environment: it registers each service with
// how a session gets its instance from its connection.
public fun interface ServerEnvironmentFactory<in C : Connection> {

    public fun ServerServiceRegistrar<C>.install()
}
