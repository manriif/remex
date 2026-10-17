package shuttle.client.stream

import kotlinx.coroutines.flow.FlowCollector
import shuttle.client.adapter.ExportAdapter

internal class StreamCollector<E, O>(
    private val adapter: ExportAdapter<E, O>,
    private val collector: FlowCollector<O>
) {

    suspend fun emit(export: E) {
        TODO("convert from E to O, then emit to the collector")
    }
}
