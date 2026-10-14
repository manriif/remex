package shuttle

import shuttle.bytecode.Bytecode
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.decode
import shuttle.codec.decodeArray
import shuttle.codec.encode
import shuttle.codec.encodeArray
import shuttle.value.Value
import shuttle.value.ValueType

public class ShuttleBinary(
    public val code: Bytecode,
    public val constants: Array<Value<*>>,
    public val locals: Array<ValueType<*>>
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object Codec : Encoder<ShuttleBinary>, Decoder<ShuttleBinary> {

        private fun <T> Encoder.Scope.encodeValue(value: Value<T>) {
            ValueType.encode(value.type)
            value.type.encode(value.value)
        }

        private fun Decoder.Scope.decodeValue(): Value<*> =
            ValueType.decode().decodeValue(this)

        override fun Encoder.Scope.encode(value: ShuttleBinary) {
            Bytecode.encode(value.code)
            encodeArray(value.constants) { encodeValue(it) }
            encodeArray(value.locals) { ValueType.encode(it) }
        }

        override fun Decoder.Scope.decode(): ShuttleBinary = ShuttleBinary(
            code = Bytecode.decode(),
            constants = decodeArray { decodeValue() },
            locals = decodeArray { ValueType.decode() },
        )
    }
}