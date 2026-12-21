package remex.server.service

import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the enums and sealed hierarchies that a service crosses, with the keys and the names
 * of their cases. The handshake matches them with those of the client, so that the positions that
 * cross are translated between both numberings.
 */
@RemexGeneratedApi
public interface ServerCaseRegistrar {

    /**
     * Registers the enum or sealed hierarchy of [type], the enum or its root, which the handshake
     * matches by its [key], named [name], with the keys of its [cases] and their [names], in the
     * order of their positions.
     */
    public fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        cases: List<Long>,
        names: List<String>
    )
}
