package remex.server.service

import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * Registers the models that a service crosses, with the keys and the names of their fields. The
 * handshake matches them with those of the client, so that a field the client lacks is skipped or
 * takes its default.
 *
 * A program orders a comparable model like Kotlin's `compareTo`, on its values read back from
 * their leaves.
 */
@RemexGeneratedApi
public interface ServerModelRegistrar {

    /**
     * Registers the model of [type], which the handshake matches by its [key], named [name], with
     * the keys of its [fields] and their [names], in the order of its primary constructor. Its
     * [order] is `null` when programs cannot order it.
     */
    public fun register(
        key: Long,
        type: KClass<*>,
        name: String,
        fields: List<Long>,
        names: List<String>,
        order: ValueOrder<*>?
    )
}
