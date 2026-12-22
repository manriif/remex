package remex.server.service

import remex.annotation.RemexGeneratedApi
import remex.server.composite.ServerCompositeRegistrar
import remex.server.fault.ServerFaultRegistrar
import remex.server.function.ServerFunctionRegistrar

/**
 * The registrars that a server service fills with its entries: its functions, faults, composites,
 * cases, models and dependencies.
 */
@RemexGeneratedApi
public interface ServerEntryRegistrars<Service> {

    /**
     * The registrar of the functions of the service.
     */
    public val functions: ServerFunctionRegistrar<Service>

    /**
     * The registrar of the faults of the service.
     */
    public val faults: ServerFaultRegistrar<Service>

    /**
     * The registrar of the composites of the service.
     */
    public val composites: ServerCompositeRegistrar

    /**
     * The registrar of the cases of the enums and sealed hierarchies the service crosses.
     */
    public val cases: ServerCaseRegistrar

    /**
     * The registrar of the fields of the models the service crosses.
     */
    public val models: ServerModelRegistrar

    /**
     * The registrar of the services the service depends on.
     */
    public val dependencies: ServerDependencyRegistrar
}
