package shuttle.server.service

import shuttle.server.composite.ServerCompositeRegistrar
import shuttle.server.fault.ServerFaultRegistrar
import shuttle.server.function.ServerFunctionRegistrar

internal class ServerServiceRegistrarsImpl<S>(
    override val functions: ServerFunctionRegistrar<S>,
    override val faults: ServerFaultRegistrar<S>,
    override val composites: ServerCompositeRegistrar
) : ServerServiceRegistrars<S>
