package shuttle.client.stream

import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter

internal class Stream<Input, T>(
    private val getter: FieldGetter<Input, StreamSource<T>>,
    layout: () -> StreamLayout<T>
) {

    private val layout by lazy(layout)

    val encoders: List<FieldEncoder<T, *>>
        get() = layout.encoders

    val streams: List<Stream<T, *>>
        get() = layout.streams

    // Read anew on each collection.
    fun source(input: Input): StreamSource<T> = getter.get(input)
}
