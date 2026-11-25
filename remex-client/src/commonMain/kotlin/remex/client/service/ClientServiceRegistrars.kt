package remex.client.service

import remex.annotation.RemexGeneratedApi
import remex.client.composite.ClientCompositeRegistrar
import remex.client.fault.ClientFaultRegistrar
import remex.client.function.ClientFunctionRegistrar

@RemexGeneratedApi
public interface ClientServiceRegistrars {

    public val functions: ClientFunctionRegistrar
    public val faults: ClientFaultRegistrar
    public val composites: ClientCompositeRegistrar
}