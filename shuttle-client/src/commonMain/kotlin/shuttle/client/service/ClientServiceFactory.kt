package shuttle.client.service

import shuttle.client.fault.FaultRegistrar
import shuttle.client.function.FunctionRegistrar

public interface ClientServiceFactory<Service> {

    public fun create(
        functions: FunctionRegistrar,
        faults: FaultRegistrar,
    ): Service
}