package remex.server.service

import remex.annotation.RemexGeneratedApi
import remex.server.composite.ServerCompositeRegistrar
import remex.server.fault.ServerFaultRegistrar
import remex.server.function.ServerFunctionRegistrar

@RemexGeneratedApi
public interface ServerServiceRegistrars<Service> {

    public val functions: ServerFunctionRegistrar<Service>
    public val faults: ServerFaultRegistrar<Service>
    public val composites: ServerCompositeRegistrar
}
