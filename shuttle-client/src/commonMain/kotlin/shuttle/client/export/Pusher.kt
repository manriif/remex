package shuttle.client.export

import shuttle.client.invocable.Invocable
import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class Pusher<T>(
    private val marker: ExportMarker,
    private val type: ValueType<T>
) : Decoder<Value<T>> {

    override fun Decoder.Scope.decode(): Value<T> = type.decodeValue(this)
}