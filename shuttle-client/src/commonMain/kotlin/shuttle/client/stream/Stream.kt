package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter

// The adapter of its elements finds their layout again in a flow nesting itself.
internal class Stream<Input, T>(
    private val getter: FieldGetter<Input, Flow<T>>,
    val adapter: Any,
    layout: () -> StreamLayout<T>
) {

    private val layout by lazy(layout)

    val encoders: List<FieldEncoder<T>>
        get() = layout.encoders

    val streams: List<Stream<T, *>>
        get() = layout.streams

    // Read anew on each collection.
    fun source(input: Input): Flow<T> = getter.get(input)
}
