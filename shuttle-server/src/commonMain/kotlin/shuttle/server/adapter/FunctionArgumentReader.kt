package shuttle.server.adapter

import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.ShuttleGeneratedApi

// Reads the leaves of a function input, which alone may hold streams and resources.
@ShuttleGeneratedApi
public interface FunctionArgumentReader : ArgumentReader {

    // A flow, valid until the function returns. Each collection reads the source anew.
    public fun <T> readFlow(element: (elements: ArgumentReader) -> T): Flow<T>

    // A collector, valid until the function returns. Each emission waits until it is taken.
    public fun <T> readFlowCollector(
        element: (value: T, results: ResultWriter) -> Unit
    ): FlowCollector<T>

    // A resource the server keeps, which the client passed by its handle.
    // It fails when the resource is not of the type bound to the handle's marker.
    public fun <T : AutoCloseable> readResource(type: KClass<T>): T
}
