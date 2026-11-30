package remex.server.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi

/**
 * Reads the leaves of a function input, which alone may hold streams, or of an element of one of
 * its flows, which may hold flows. Their elements may hold resources, like the input.
 */
@RemexGeneratedApi
public interface FunctionArgumentReader : ResourceArgumentReader {

    /**
     * Reads a flow, valid until the function returns. Each collection reads the source anew. A
     * flow of an element is read while its element is the current one.
     */
    public fun <T> readFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T>

    /**
     * Reads a flow collector, valid until the function returns. Each emission waits until it is
     * taken.
     */
    public fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>

    /**
     * Reads a nullable flow, `null` when the client gives no stream, below an absent model.
     */
    public fun <T> readNullableFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T>?

    /**
     * Reads a nullable flow collector, `null` when the client gives no stream, below an absent
     * model.
     */
    public fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>?

    override fun absent(): FunctionArgumentReader
}
