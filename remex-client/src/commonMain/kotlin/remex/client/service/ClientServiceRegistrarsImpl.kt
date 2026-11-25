package remex.client.service

import remex.client.composite.ClientCompositeRegistrar
import remex.client.fault.ClientFaultRegistrar
import remex.client.function.ClientFunctionRegistrar

internal class ClientServiceRegistrarsImpl(
    override val functions: ClientFunctionRegistrar,
    override val faults: ClientFaultRegistrar,
    override val composites: ClientCompositeRegistrar
) : ClientServiceRegistrars