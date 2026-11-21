package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.composite.ServerCompositeRegistrar
import shuttle.server.fault.ServerFaultRegistrar
import shuttle.server.function.ServerFunctionRegistrar

@ShuttleGeneratedApi
public interface ServerServiceRegistrars<Service> {

    public val functions: ServerFunctionRegistrar<Service>
    public val faults: ServerFaultRegistrar<Service>
    public val composites: ServerCompositeRegistrar
}
