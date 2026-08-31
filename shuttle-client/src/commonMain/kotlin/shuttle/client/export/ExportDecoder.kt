package shuttle.client.export

import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class ExportDecoder<T>(
    val marker: ExportMarker,
    val type: ValueType<T>
) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = type.decodeValue(this)
}