package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter

internal class Stream<Input, T>(
    private val getter: FieldGetter<Input, Flow<T>>,
    val encoders: Map<Short, FieldEncoder<T, *>>,
    val streams: List<Stream<T, *>>
) {

    fun flow(input: Input): Flow<T> = getter.get(input)
}
