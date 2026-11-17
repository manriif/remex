package shuttle.server.service

import shuttle.server.composite.ServerCompositeRegistrar
import shuttle.server.fault.ServerFaultRegistrar
import shuttle.server.function.ServerFunctionRegistrar

internal class ServerServiceRegistrarsImpl(
    override val functions: ServerFunctionRegistrar,
    override val faults: ServerFaultRegistrar,
    override val composites: ServerCompositeRegistrar
) : ServerServiceRegistrars