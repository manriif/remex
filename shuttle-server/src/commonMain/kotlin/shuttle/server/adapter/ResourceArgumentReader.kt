package shuttle.server.adapter

import kotlin.reflect.KClass
import shuttle.annotation.ShuttleGeneratedApi

// Reads the leaves of a value that may hold resources: a function input or a flow element.
@ShuttleGeneratedApi
public interface ResourceArgumentReader : ArgumentReader {

    // A resource the server keeps, which the client passed by its handle.
    // It fails when the resource is not of the type bound to the handle's marker.
    public fun <T : AutoCloseable> readResource(type: KClass<T>): T

    // Null for a nullable handle, or below an absent model.
    public fun <T : AutoCloseable> readNullableResource(type: KClass<T>): T?
}
