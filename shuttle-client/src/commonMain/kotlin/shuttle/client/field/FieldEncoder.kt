package shuttle.client.field

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.message.encodeLeaf
import shuttle.message.leaf
import shuttle.value.ValueType

internal class FieldEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) {

    fun encode(input: Input, scope: Encoder.Scope) {
        type.encode(scope, getter.get(input))
    }

    // With its type, for the elements of a flow, which the server cannot type.
    fun encodeLeaf(input: Input, scope: Encoder.Scope) {
        scope.encodeLeaf(type.leaf(getter.get(input)))
    }
}