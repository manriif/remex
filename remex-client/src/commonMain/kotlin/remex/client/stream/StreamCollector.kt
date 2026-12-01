package remex.client.stream

import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.ExportAdapter
import remex.client.field.FieldGetter
import remex.internal.session.crossingCapacity

/**
 * A nullable collector is null when the input gives none, which the program reads before using.
 */
internal class StreamCollector<Input, T>(
    private val getter: FieldGetter<Input, FlowCollector<T>?>,
    val adapter: ExportAdapter<*, T>
) {

    fun collector(input: Input): FlowCollector<T>? = getter.get(input)

    /**
     * How many elements the server emits ahead of the collector. The flow returned to the caller
     * is buffered like a flow crossing. A collector of the caller takes each element before the
     * emit of the program returns.
     */
    fun capacity(input: Input, window: Int): Int =
        if (collector(input) is DownstreamCollector) crossingCapacity(null, window) else 0
}