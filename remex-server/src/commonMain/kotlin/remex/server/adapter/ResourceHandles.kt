package remex.server.adapter

import kotlin.reflect.KClass
import remex.annotation.RemexGeneratedApi
import remex.resource.ResourceHandle

// The handle of a resource in a model on the server, like a field of an output or a nested
// input. The client receives a handle of its own connection in its place.
@RemexGeneratedApi
public fun <T> resourceHandle(resource: AutoCloseable): ResourceHandle<T> =
    ServerResourceHandle(resource)

// The resource of a handle the server holds, of the type bound to the handle's marker.
@RemexGeneratedApi
public fun <R : AutoCloseable> resource(handle: ResourceHandle<*>, type: KClass<R>): R {
    val resource = when (handle) {
        is ServerResourceHandle<*> -> handle.resource
        else -> error("The handle belongs to a client, the server only holds its own")
    }

    require(type.isInstance(resource)) { "The resource is not a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return resource as R
}

// Closing it closes the resource. Remex closes it again quietly, at most.
private class ServerResourceHandle<T>(val resource: AutoCloseable) : ResourceHandle<T> {

    override suspend fun close() = resource.close()
}
