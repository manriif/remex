package shuttle.client.adapter

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImportEncoder<Input, T>(
    val property: KProperty1<Input, T>,
    val type: ValueType<T>
) {

    fun encode(scope: Encoder.Scope, input: Input) {
        type.encode(scope, property.get(input))
    }
}