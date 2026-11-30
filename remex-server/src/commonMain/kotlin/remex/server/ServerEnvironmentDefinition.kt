package remex.server

import remex.server.service.ServerServiceRegistrar

/**
 * The services that a server offers, with how each session gets their instances from the metadata
 * of its connection. The companion of each server environment returns one, like
 * `AppServerEnvironment { NotesServerService(store) }`.
 *
 * @param M the type of the metadata of the connections
 */
public fun interface ServerEnvironmentDefinition<in M> {

    /**
     * Registers each service of the environment, with how a session gets its instance from the
     * metadata of its connection.
     */
    public fun ServerServiceRegistrar<M>.registerServices()
}
