package shuttle.client.stream

import kotlinx.coroutines.flow.Flow
import shuttle.client.field.Field
import shuttle.client.field.FieldGetter

internal class StreamField<Input, T>(private val getter: FieldGetter<Input, Flow<T>>) {

    val streamFields = mutableListOf<StreamField<T, *>>()
    val fields = mutableListOf<Field<T, *>>()

    fun toStream(): Stream<Input, T> = Stream(
        getter = getter,
        encoders = fields.associate { field -> field.variable.index to field.toEncoder() },
        streams = streamFields.map { it.toStream() }
    )
}