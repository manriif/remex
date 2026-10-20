package shuttle.client.service

import shuttle.client.function.FunctionFactory

public interface ClientServiceFactory<Service> {

    public fun create(factory: FunctionFactory): Service
}