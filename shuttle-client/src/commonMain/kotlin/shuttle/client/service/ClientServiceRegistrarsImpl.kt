package shuttle.client.service

import shuttle.client.fault.FaultRegistrar
import shuttle.client.function.FunctionRegistrar

internal class ClientServiceRegistrarsImpl(
    override val functions: FunctionRegistrar,
    override val faults: FaultRegistrar
) : ClientServiceRegistrars