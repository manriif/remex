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

    // An object of a handle a program passed, of the type bound to the handle's marker.
    public fun <T : Any> readHandle(type: KClass<T>): T

    // Null for a nullable handle, or below an absent model.
    public fun <T : Any> readNullableHandle(type: KClass<T>): T?

    // A collection, which came whole, its elements read like those of a flow.
    public fun <T> readList(element: (elements: ResourceArgumentReader) -> T): List<T>

    public fun <T> readNullableList(element: (elements: ResourceArgumentReader) -> T): List<T>?

    public fun <T> readSet(element: (elements: ResourceArgumentReader) -> T): Set<T>

    public fun <T> readNullableSet(element: (elements: ResourceArgumentReader) -> T): Set<T>?

    // A map, which came whole as its entries, each read as a key then a value.
    public fun <K, V> readMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>

    public fun <K, V> readNullableMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>?

    // A value of a sealed hierarchy, read for its case: its index among the cases, from first.
    public fun <T> readSealed(
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T

    public fun <T> readNullableSealed(
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T?

    // A value of a type parameter of a function, as the server holds it without knowing its type:
    // equal to another when all its leaves are, null for an absent one.
    public fun readGeneric(): Any?
}
