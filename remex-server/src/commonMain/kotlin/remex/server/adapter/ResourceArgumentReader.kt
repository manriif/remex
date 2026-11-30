package remex.server.adapter

import kotlin.reflect.KClass
import remex.annotation.RemexGeneratedApi

/**
 * Reads the leaves of a value that may hold resources: a function input or a flow element.
 */
@RemexGeneratedApi
public interface ResourceArgumentReader : ArgumentReader {

    /**
     * Reads a resource that the server keeps, which the client passed by its handle.
     *
     * @throws IllegalArgumentException if the resource is not of [type], the type bound to the
     * marker of the handle
     */
    public fun <T : AutoCloseable> readResource(type: KClass<T>): T

    /**
     * Reads a nullable resource, `null` for a nullable handle or below an absent model.
     */
    public fun <T : AutoCloseable> readNullableResource(type: KClass<T>): T?

    /**
     * Reads the object of a handle that a program passed, of [type], the type bound to the marker
     * of the handle.
     */
    public fun <T : Any> readHandle(type: KClass<T>): T

    /**
     * Reads a nullable handle object, `null` for a nullable handle or below an absent model.
     */
    public fun <T : Any> readNullableHandle(type: KClass<T>): T?

    /**
     * Reads a list, which came whole, its elements read like those of a flow.
     */
    public fun <T> readList(element: (elements: ResourceArgumentReader) -> T): List<T>

    /**
     * Reads a nullable list, its elements read with [element].
     */
    public fun <T> readNullableList(element: (elements: ResourceArgumentReader) -> T): List<T>?

    /**
     * Reads a set, which came whole, its elements read with [element].
     */
    public fun <T> readSet(element: (elements: ResourceArgumentReader) -> T): Set<T>

    /**
     * Reads a nullable set, its elements read with [element].
     */
    public fun <T> readNullableSet(element: (elements: ResourceArgumentReader) -> T): Set<T>?

    /**
     * Reads a map, which came whole as its entries, each read as a key then a value.
     */
    public fun <K, V> readMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>

    /**
     * Reads a nullable map, its keys read with [key] and its values with [value].
     */
    public fun <K, V> readNullableMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>?

    /**
     * Reads a value of the sealed hierarchy of [key] with [read], given the index of its case among
     * the [cases] that start at [first], as the server numbers them.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    public fun <T> readSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T

    /**
     * Reads a nullable value of a sealed hierarchy, like [readSealed].
     */
    public fun <T> readNullableSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T?

    /**
     * Reads a value of a type parameter of a function, as the server holds it without knowing its
     * type. It equals another when all its leaves do, and it is `null` for an absent one.
     */
    public fun readGeneric(): Any?

    override fun absent(): ResourceArgumentReader
}
