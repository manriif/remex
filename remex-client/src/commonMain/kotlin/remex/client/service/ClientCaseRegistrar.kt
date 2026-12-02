package remex.client.service

import remex.annotation.RemexGeneratedApi

/**
 * Registers the enums and the sealed hierarchies that a service crosses, with the keys of their
 * cases. The handshake sends them, so the server matches the cases by name and translates their
 * positions. The generated stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientCaseRegistrar {

    /**
     * Registers the enum or sealed hierarchy of [key], with the keys of its [cases] in the order of
     * their positions.
     */
    public fun register(key: Long, cases: List<Long>)
}
