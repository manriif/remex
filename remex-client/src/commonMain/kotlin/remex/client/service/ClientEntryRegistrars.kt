package remex.client.service

import remex.annotation.RemexGeneratedApi
import remex.client.composite.ClientCompositeRegistrar
import remex.client.fault.ClientFaultRegistrar
import remex.client.function.ClientFunctionRegistrar

/**
 * The registrars that the generated stub of a client service fills with its functions, faults,
 * composites, cases and models.
 */
@RemexGeneratedApi
public interface ClientEntryRegistrars {

    /**
     * The registrar of the functions of the service.
     */
    public val functions: ClientFunctionRegistrar
    /**
     * The registrar of the faults of the service.
     */
    public val faults: ClientFaultRegistrar
    /**
     * The registrar of the composites of the service.
     */
    public val composites: ClientCompositeRegistrar
    /**
     * The registrar of the cases of the enums and sealed hierarchies the service crosses.
     */
    public val cases: ClientCaseRegistrar
    /**
     * The registrar of the fields of the models the service crosses.
     */
    public val models: ClientModelRegistrar
}