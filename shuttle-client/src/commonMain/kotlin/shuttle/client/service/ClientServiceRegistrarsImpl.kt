package shuttle.client.service

import shuttle.client.fault.ClientFaultRegistrar
import shuttle.client.function.ClientFunctionRegistrar

internal class ClientServiceRegistrarsImpl(
    override val functions: ClientFunctionRegistrar,
    override val faults: ClientFaultRegistrar
) : ClientServiceRegistrars