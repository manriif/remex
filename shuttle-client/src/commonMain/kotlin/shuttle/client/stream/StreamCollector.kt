package shuttle.client.stream

import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.client.field.FieldGetter

internal class StreamCollector<Input, T>(
    private val getter: FieldGetter<Input, FlowCollector<T>>,
    val adapter: ExportAdapter<*, T>
) {

    fun collector(input: Input): FlowCollector<T> = getter.get(input)
}