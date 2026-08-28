package shuttle.client.external

import shuttle.codec.Decoder
import shuttle.codec.decode
import shuttle.value.ValueType
import shuttle.value.Value

internal class Exporter<T>(val type: ValueType<T>) {

    private var _value: Value<T>? = null

    val value: Value<T>
        get() = checkNotNull(_value) { "Value was not exported" }

    fun export(scope: Decoder.Scope) {
        _value = type.toValue(type.decode(scope))
    }
}