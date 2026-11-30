package remex.server.service

import remex.annotation.RemexGeneratedApi

/**
 * The entries of a server service, which a server registers once. The companion of each server
 * service implements it.
 */
@RemexGeneratedApi
public interface ServerServiceDefinition<Service> {

    /**
     * Registers each entry of the service, which takes the instance that its session bound.
     */
    public fun register(registrars: ServerEntryRegistrars<Service>)
}
