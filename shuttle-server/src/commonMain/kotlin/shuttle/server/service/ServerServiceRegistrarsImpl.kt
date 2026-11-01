package shuttle.server.service

import shuttle.server.fault.ServerFaultRegistrar
import shuttle.server.function.ServerFunctionRegistrar

internal class ServerServiceRegistrarsImpl(
    override val functions: ServerFunctionRegistrar,
    override val faults: ServerFaultRegistrar
) : ServerServiceRegistrars