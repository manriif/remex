package shuttle.client.stream

import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapters.ExportAdapter
import shuttle.client.field.FieldGetter

// A null adapter means builtin elements, which are emitted as decoded.
internal class StreamCollector<Input, T>(
    private val getter: FieldGetter<Input, FlowCollector<T>>,
    val adapter: ExportAdapter<*, T>?
) {

    fun collector(input: Input): FlowCollector<T> = getter.get(input)
}