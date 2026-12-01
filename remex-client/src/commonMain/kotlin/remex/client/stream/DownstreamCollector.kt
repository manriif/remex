package remex.client.stream

import kotlinx.coroutines.flow.FlowCollector

/**
 * The collector of the flow itself. Its failures belong to the collection, never the program.
 */
internal class DownstreamCollector<T>(private val collector: FlowCollector<T>) : FlowCollector<T> {

    override suspend fun emit(value: T) = collector.emit(value)
}
