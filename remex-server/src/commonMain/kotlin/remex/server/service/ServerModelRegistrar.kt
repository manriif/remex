package remex.server.service

import remex.annotation.RemexGeneratedApi

/**
 * Registers the models that a service crosses, with the keys and the names of their fields. The
 * handshake matches them with those of the client, so that a field the client lacks is skipped or
 * takes its default.
 */
@RemexGeneratedApi
public interface ServerModelRegistrar {

    /**
     * Registers the model of [key], named [name], with the keys of its [fields] and their [names],
     * in the order of its primary constructor.
     */
    public fun register(key: Long, name: String, fields: List<Long>, names: List<String>)
}
