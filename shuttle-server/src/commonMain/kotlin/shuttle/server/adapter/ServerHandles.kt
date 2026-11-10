package shuttle.server.adapter

import kotlin.reflect.KClass
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.handle.ServerHandle

// The handle of an object in a model on the server, like a field of an output or a nested input.
@ShuttleGeneratedApi
public fun <T> serverHandle(value: Any): ServerHandle<T> = ObjectHandle(value)

// The object of a handle, of the type bound to the handle's marker.
@ShuttleGeneratedApi
public fun <R : Any> handleValue(handle: ServerHandle<*>, type: KClass<R>): R {
    val value = when (handle) {
        is ObjectHandle<*> -> handle.value
        else -> error("Only the server creates handles")
    }

    require(type.isInstance(value)) { "The handle does not hold a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return value as R
}

@OptIn(ShuttleGeneratedApi::class)
private class ObjectHandle<T>(val value: Any) : ServerHandle<T>
