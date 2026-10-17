package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter

internal class Stream<Input, T>(
    private val getter: FieldGetter<Input, Flow<T>>,
    layout: () -> StreamLayout<T>
) {

    private val layout by lazy(layout)

    val encoders: List<FieldEncoder<T, *>>
        get() = layout.encoders

    val streams: List<Stream<T, *>>
        get() = layout.streams

    fun flow(input: Input): Flow<T> = getter.get(input)
}
