package remex.client

import remex.client.service.ClientServiceRegistrar

public fun interface ClientEnvironmentFactory<Services> {

    public fun ClientServiceRegistrar.create(): Services
}
