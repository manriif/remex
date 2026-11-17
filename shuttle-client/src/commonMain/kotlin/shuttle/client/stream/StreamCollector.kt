package shuttle.client.stream

import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.client.field.FieldGetter
import shuttle.session.crossingCapacity

internal class StreamCollector<Input, T>(
    private val getter: FieldGetter<Input, FlowCollector<T>>,
    val adapter: ExportAdapter<*, T>
) {

    fun collector(input: Input): FlowCollector<T> = getter.get(input)

    // How many elements the server emits ahead of the collector. The flow returned to the caller
    // is buffered like a flow crossing. A collector of the caller takes each element before the
    // emit of the program returns.
    fun capacity(input: Input): Int =
        if (collector(input) is DownstreamCollector) crossingCapacity(null) else 0
}