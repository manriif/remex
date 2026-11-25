package remex.server.service

import remex.server.composite.ServerCompositeRegistrar
import remex.server.fault.ServerFaultRegistrar
import remex.server.function.ServerFunctionRegistrar

internal class ServerServiceRegistrarsImpl<S>(
    override val functions: ServerFunctionRegistrar<S>,
    override val faults: ServerFaultRegistrar<S>,
    override val composites: ServerCompositeRegistrar
) : ServerServiceRegistrars<S>
