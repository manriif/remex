package shuttle.client.field

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.value.ValueType

internal class FieldEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) {

    fun encode(input: Input, scope: Encoder.Scope) {
        type.encode(scope, getter.get(input))
    }
}