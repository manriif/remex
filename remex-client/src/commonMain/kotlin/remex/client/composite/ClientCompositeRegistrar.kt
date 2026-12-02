package remex.client.composite

import remex.adapter.Mapper
import remex.annotation.RemexGeneratedApi

/**
 * Registers the composites that a service declares, by the key of their type, mapper and transfer.
 * The server rebuilds their Kotlin values from them, like to give the text of one. The generated
 * stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientCompositeRegistrar {

    /**
     * Registers the composite of [key], named [name], with its [mapper].
     */
    public fun register(key: Long, name: String, mapper: Mapper<*, *>)
}
