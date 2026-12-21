package remex.server.adapter

import kotlin.reflect.KClass
import remex.annotation.RemexGeneratedApi
import remex.handle.ResourceHandle
import remex.server.SuspendCloseable
import remex.server.resource.checkResource
import remex.server.resource.closeResource

/**
 * Returns the handle of a resource in a model on the server, like a field of an output or a
 * nested input. The client receives a handle of its own connection in its place.
 *
 * @param resource an [AutoCloseable] or a [SuspendCloseable]
 * @throws IllegalArgumentException if the resource is neither
 */
@RemexGeneratedApi
public fun <T> resourceHandle(resource: Any): ResourceHandle<T> {
    checkResource(resource)
    return ServerResourceHandle(resource)
}

/**
 * Returns the resource of a handle that the server holds.
 *
 * @throws IllegalArgumentException if the resource is not of [type], the type bound to the marker
 * of the handle
 */
@RemexGeneratedApi
public fun <R : Any> resource(handle: ResourceHandle<*>, type: KClass<R>): R {
    val resource = when (handle) {
        is ServerResourceHandle<*> -> handle.resource
        else -> error("The handle belongs to a client, the server only holds its own")
    }

    require(type.isInstance(resource)) { "The resource is not a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return resource as R
}

// Closing it closes the resource. Remex closes it again quietly, at most.
private class ServerResourceHandle<T>(val resource: Any) : ResourceHandle<T> {

    override suspend fun close() = closeResource(resource)
}
