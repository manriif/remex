package shuttle.client

import shuttle.client.service.ClientServiceRegistrar

public fun interface ClientEnvironmentFactory<Services> {

    public fun ClientServiceRegistrar.create(): Services
}
