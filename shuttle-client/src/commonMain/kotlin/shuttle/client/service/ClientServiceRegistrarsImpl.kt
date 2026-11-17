package shuttle.client.service

import shuttle.client.composite.ClientCompositeRegistrar
import shuttle.client.fault.ClientFaultRegistrar
import shuttle.client.function.ClientFunctionRegistrar

internal class ClientServiceRegistrarsImpl(
    override val functions: ClientFunctionRegistrar,
    override val faults: ClientFaultRegistrar,
    override val composites: ClientCompositeRegistrar
) : ClientServiceRegistrars