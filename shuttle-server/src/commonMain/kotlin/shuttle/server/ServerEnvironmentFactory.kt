package shuttle.server

import shuttle.server.service.ServerServiceRegistrar

public fun interface ServerEnvironmentFactory {

    public fun ServerServiceRegistrar.install()
}