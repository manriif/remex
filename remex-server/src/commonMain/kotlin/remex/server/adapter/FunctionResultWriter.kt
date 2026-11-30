package remex.server.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Writes a value that a function gives, its output or an element that it emits, which may hold
 * resources.
 */
@RemexGeneratedApi
public interface FunctionResultWriter : ResultWriter {

    /**
     * Writes a resource, which Remex owns from now on and closes once nothing can reach it.
     */
    public fun writeResource(value: AutoCloseable)

    /**
     * Writes a nullable resource, `null` for a nullable handle or below an absent model.
     */
    public fun writeNullableResource(value: AutoCloseable?)

    /**
     * Writes the object of a handle, which stays on the server. Remex never closes it.
     */
    public fun writeHandle(value: Any)

    /**
     * Writes a nullable handle object, `null` for a nullable handle or below an absent model.
     */
    public fun writeNullableHandle(value: Any?)

    /**
     * Writes a list. The list itself is kept, and each element is written when a program first
     * reads it.
     */
    public fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a nullable list, like [writeList].
     */
    public fun <T> writeNullableList(
        value: List<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a map. The map itself is kept. Each key is written once a program first reads the
     * map, and each value when a program first reads it.
     */
    public fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a nullable map, like [writeMap].
     */
    public fun <K, V> writeNullableMap(
        map: Map<K, V>?,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a set. The set itself is kept, and each element is written once a program first
     * reads the set, since a set finds an element by its hash.
     */
    public fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a nullable set, like [writeSet].
     */
    public fun <T> writeNullableSet(
        value: Set<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes an array, which is wrapped once, so a program changes its own elements, never the
     * array itself.
     */
    public fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a nullable array, like [writeArray].
     */
    public fun <T> writeNullableArray(
        value: Array<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes a value of the sealed hierarchy of [key], by its [case] as the server numbers it. Its
     * fields are written when a program first reads them.
     *
     * @throws IllegalStateException if the client does not know the case
     */
    public fun <T> writeSealed(
        key: Long,
        case: Short,
        value: T,
        fields: (value: T, results: FunctionResultWriter) -> Unit
    )

    /**
     * Writes `null` for a nullable sealed value, or below an absent model.
     */
    public fun writeNullSealed()

    /**
     * Writes a value of a type parameter of a function as it was read, or `null`.
     */
    public fun writeGeneric(value: Any?)
}
