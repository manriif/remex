package shuttle.client.external

import shuttle.codec.Decoder
import shuttle.value.Value
import shuttle.value.ValueType

internal class ExportResolver<T>(val type: ValueType<T>): Export<T> {

    private var _currentValue: Value<T>? = null

    val currentValue: Value<T>
        get() = checkNotNull(_currentValue) { "Value was not exported" }

    fun decode(scope: Decoder.Scope) {
        _currentValue = type.decodeValue(scope)
    }
}