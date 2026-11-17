package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Writes a value a function gives, its output or an element it emits, which may hold resources.
@ShuttleGeneratedApi
public interface FunctionResultWriter : ResultWriter {

    // Shuttle owns the resource from now on, and closes it once nothing can reach it.
    public fun writeResource(value: AutoCloseable)

    // Null for a nullable handle, or below an absent model.
    public fun writeNullableResource(value: AutoCloseable?)

    // The object of a handle, which stays on the server. Shuttle never closes it.
    public fun writeHandle(value: Any)

    // Null for a nullable handle, or below an absent model.
    public fun writeNullableHandle(value: Any?)

    // The list itself is kept, each element written when a program first reads it.
    public fun <T> writeList(
        value: List<T>,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    public fun <T> writeNullableList(
        value: List<T>?,
        element: (value: T, results: FunctionResultWriter) -> Unit
    )

    // A map is kept, each key written once a program first reads the map, each value when a
    // program first reads it.
    public fun <K, V> writeMap(
        map: Map<K, V>,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    )

    public fun <K, V> writeNullableMap(
        map: Map<K, V>?,
        key: (key: K, results: FunctionResultWriter) -> Unit,
        value: (value: V, results: FunctionResultWriter) -> Unit
    )

    // A set is kept, each element written once a program first reads it, since a set finds an
    // element by its hash.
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

    // A value of a sealed hierarchy, by its case. Its fields are written when a program first
    // reads them.
    public fun <T> writeSealed(
        case: Short,
        value: T,
        fields: (value: T, results: FunctionResultWriter) -> Unit
    )

    // Null for a nullable sealed value, or below an absent model.
    public fun writeNullSealed()

    // A value of a type parameter of a function as it was read, or null.
    public fun writeGeneric(value: Any?)
}
