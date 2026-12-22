package remex.client.stream

import kotlinx.coroutines.flow.FlowCollector

/**
 * A collector of the caller that the server runs ahead of, by [capacity] elements. Its failures
 * end the call, like those of the flow returned to the caller.
 */
internal class BufferedCollector<T>(
    private val collector: FlowCollector<T>,
    val capacity: Int
) : FlowCollector<T> {

    override suspend fun emit(value: T) = collector.emit(value)
}
