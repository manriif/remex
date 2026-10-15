package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import shuttle.client.field.FieldGetter

internal class Stream<Input, T>(
    private val getter: FieldGetter<Input, Flow<T>>,
    layout: () -> StreamLayout<T>
) {

    // Built on first use, so a recursive element type only expands as deep as the data.
    private val layout by lazy(layout)

    val encoders get() = layout.encoders

    val streams get() = layout.streams

    fun flow(input: Input): Flow<T> = getter.get(input)
}
