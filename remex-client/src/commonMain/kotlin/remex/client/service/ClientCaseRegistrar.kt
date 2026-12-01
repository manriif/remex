package remex.client.service

import remex.annotation.RemexGeneratedApi

/**
 * The enums and sealed hierarchies that a service crosses, with the keys of their cases. The
 * handshake sends them, so that the server matches the cases by name and translates the positions
 * that cross.
 */
@RemexGeneratedApi
public interface ClientCaseRegistrar {

    /**
     * Registers the enum or sealed hierarchy of [key], with the keys of its [cases] in the order of
     * their positions.
     */
    public fun register(key: Long, cases: List<Long>)
}
