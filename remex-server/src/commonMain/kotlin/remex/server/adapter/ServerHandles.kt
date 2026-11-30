package remex.server.adapter

import kotlin.reflect.KClass
import remex.annotation.RemexGeneratedApi
import remex.handle.ServerHandle

/**
 * Returns the handle of an object in a model on the server, like a field of an output or a
 * nested input.
 */
@RemexGeneratedApi
public fun <T> serverHandle(value: Any): ServerHandle<T> = ObjectHandle(value)

/**
 * Returns the object of a handle.
 *
 * @throws IllegalArgumentException if the object is not of [type], the type bound to the marker
 * of the handle
 */
@RemexGeneratedApi
public fun <R : Any> handleValue(handle: ServerHandle<*>, type: KClass<R>): R {
    val value = when (handle) {
        is ObjectHandle<*> -> handle.value
        else -> error("Only the server creates handles")
    }

    require(type.isInstance(value)) { "The handle does not hold a ${type.simpleName}" }

    @Suppress("UNCHECKED_CAST")
    return value as R
}

private class ObjectHandle<T>(val value: Any) : ServerHandle<T>
