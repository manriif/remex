package shuttle.client.service

import shuttle.client.fault.FaultRegistrar
import shuttle.client.function.FunctionRegistrar

public interface ClientServiceRegistrars {

    public val functions: FunctionRegistrar
    public val faults: FaultRegistrar
}