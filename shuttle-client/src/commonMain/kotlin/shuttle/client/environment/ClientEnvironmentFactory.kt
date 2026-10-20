package shuttle.client.environment

import shuttle.client.service.ClientServiceRegistrar

public interface ClientEnvironmentFactory<Environment> {

    public fun ClientServiceRegistrar.create(): Environment
}