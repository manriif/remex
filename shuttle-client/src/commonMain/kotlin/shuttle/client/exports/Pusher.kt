package shuttle.client.exports

import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class Pusher<T>(
    val export: LabelledExport<T>,
    val type: ValueType<T>
) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = type.decodeValue(this)
}