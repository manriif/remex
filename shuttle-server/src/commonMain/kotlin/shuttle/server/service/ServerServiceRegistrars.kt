package shuttle.server.service

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.composite.ServerCompositeRegistrar
import shuttle.server.fault.ServerFaultRegistrar
import shuttle.server.function.ServerFunctionRegistrar

@ShuttleGeneratedApi
public interface ServerServiceRegistrars {

    public val functions: ServerFunctionRegistrar
    public val faults: ServerFaultRegistrar
    public val composites: ServerCompositeRegistrar
}