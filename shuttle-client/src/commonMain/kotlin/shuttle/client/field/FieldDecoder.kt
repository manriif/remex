package shuttle.client.field

import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class FieldDecoder<T>(val type: ValueType<T>) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = type.decodeValue(this)
}