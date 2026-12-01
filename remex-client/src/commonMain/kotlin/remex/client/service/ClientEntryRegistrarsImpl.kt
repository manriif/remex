package remex.client.service

import remex.client.composite.ClientCompositeRegistrar
import remex.client.fault.ClientFaultRegistrar
import remex.client.function.ClientFunctionRegistrar

internal class ClientEntryRegistrarsImpl(
    override val functions: ClientFunctionRegistrar,
    override val faults: ClientFaultRegistrar,
    override val composites: ClientCompositeRegistrar,
    override val cases: ClientCaseRegistrar,
    override val models: ClientModelRegistrar
) : ClientEntryRegistrars