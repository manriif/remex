package shuttle.client.service

import shuttle.client.fault.ClientFaultRegistrar
import shuttle.client.function.ClientFunctionRegistrar

public interface ClientServiceRegistrars {

    public val functions: ClientFunctionRegistrar
    public val faults: ClientFaultRegistrar
}