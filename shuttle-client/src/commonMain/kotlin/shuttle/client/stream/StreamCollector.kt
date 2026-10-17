package shuttle.client.stream

import kotlinx.coroutines.flow.MutableSharedFlow
import shuttle.client.adapter.ExportAdapter

internal abstract class StreamCollector<E, O>(private val adapter: ExportAdapter<E, O>) {

    protected abstract suspend fun emit(value: O)

    suspend fun emit(export: E) {
        TODO("convert from E to O")
    }
}

internal class CollectionStreamCollector<E, O>(
    adapter: ExportAdapter<E, O>,
    private val collection: MutableCollection<O>
): StreamCollector<E, O>(adapter) {

    override suspend fun emit(value: O) {
        collection.add(value)
    }
}

internal class FlowStreamCollector<E, O>(
    adapter: ExportAdapter<E, O>,
    private val flow: MutableSharedFlow<O>
): StreamCollector<E, O>(adapter) {

    override suspend fun emit(value: O) {
        flow.emit(value)
    }
}