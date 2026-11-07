package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Writes a value a function gives, its output or an element it emits, which may hold resources.
@ShuttleGeneratedApi
public interface FunctionResultWriter : ResultWriter {

    // Shuttle owns the resource from now on, and closes it once nothing can reach it.
    public fun writeResource(value: AutoCloseable)

    // Null for a nullable handle, or below an absent model.
    public fun writeNullableResource(value: AutoCloseable?)
}
