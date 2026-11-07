package shuttle.server.adapter

import kotlin.reflect.KClass
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.resource.ResourceHandle

// The handle of a resource in a model on the server, like a field of an output or a nested
// input. The client receives a handle of its own connection in its place.
@ShuttleGeneratedApi
public fun <T> resourceHandle(resource: AutoCloseable): ResourceHandle<T> =
    ServerResourceHandle(resource)

// The resource of a handle the server holds, of the type bound to the handle's marker.
@ShuttleGeneratedApi
public fun <R : AutoCloseable> resource(handle: ResourceHandle<*>, type: KClass<R>): R {
    val resource = when (handle) {
        is ServerResourceHandle<*> -> handle.resource
        else -> error("The handle belongs to a client, the server only holds its own")
    }

    require(type.isInstance(resource)) { "The resource is not a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return resource as R
}

// Closing it closes the resource. Shuttle closes it again quietly, at most.
@OptIn(ShuttleGeneratedApi::class)
private class ServerResourceHandle<T>(val resource: AutoCloseable) : ResourceHandle<T> {

    override suspend fun close() = resource.close()
}
