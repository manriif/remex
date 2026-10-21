package shuttle.client

import shuttle.client.service.ClientServiceRegistrar

public interface ClientEnvironmentFactory<Services> {

    public fun ClientServiceRegistrar.create(): Services
}