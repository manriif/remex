package shuttle.server.adapter

import shuttle.annotation.ShuttleGeneratedApi

// Writes the output of a function, which alone may be a resource.
@ShuttleGeneratedApi
public interface FunctionResultWriter : ResultWriter {

    // Shuttle owns the resource from now on, and closes it once nothing can reach it.
    public fun writeResource(value: AutoCloseable)
}
