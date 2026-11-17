package shuttle.client.service

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.composite.ClientCompositeRegistrar
import shuttle.client.fault.ClientFaultRegistrar
import shuttle.client.function.ClientFunctionRegistrar

@ShuttleGeneratedApi
public interface ClientServiceRegistrars {

    public val functions: ClientFunctionRegistrar
    public val faults: ClientFaultRegistrar
    public val composites: ClientCompositeRegistrar
}