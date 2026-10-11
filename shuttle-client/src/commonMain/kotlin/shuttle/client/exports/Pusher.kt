package shuttle.client.exports

import shuttle.client.compiler.reference.Reference
import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class Pusher<T>(
    val primitive: Reference.Primitive<T, *>,
    val type: ValueType<T>
) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = type.decodeValue(this)
}