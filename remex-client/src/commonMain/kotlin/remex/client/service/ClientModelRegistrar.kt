package remex.client.service

import remex.adapter.TwinDescriptor
import remex.annotation.RemexGeneratedApi

/**
 * Registers the models that a service crosses, with the keys of their fields. The handshake sends
 * them, so the server skips the fields that the client lacks, or fills them with their defaults.
 * The generated stub of the service calls it.
 */
@RemexGeneratedApi
public interface ClientModelRegistrar {

    /**
     * Registers the model of [key], named [name], with the keys of its [fields] in the order of its
     * primary constructor. A model that programs can order gives the [descriptor] of its twin,
     * `null` otherwise.
     */
    public fun register(
        key: Long,
        name: String,
        fields: List<Long>,
        descriptor: TwinDescriptor<*>?
    )
}
