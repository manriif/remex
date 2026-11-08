package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Writes a value a function gives, its output or an element it emits, which may hold resources.
@ShuttleGeneratedApi
public interface FunctionResultWriter : ResultWriter {

    // Shuttle owns the resource from now on, and closes it once nothing can reach it.
    public fun writeResource(value: AutoCloseable)

    // Null for a nullable handle, or below an absent model.
    public fun writeNullableResource(value: AutoCloseable?)

    // The list itself is kept, each element written when a program first reads it.
    public fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    public fun <T> writeNullableList(
        value: List<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    // A map is written as the list of its entries, each a key then a value, in its order.
    public fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    )

    // A set is written as the list of its elements, in its order.
    public fun <T> writeSet(
        value: Set<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    public fun <T> writeNullableSet(
        value: Set<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    // An array is wrapped once, so a program changes its own elements, never the array itself.
    public fun <T> writeArray(
        value: Array<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    public fun <T> writeNullableArray(
        value: Array<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )
}
