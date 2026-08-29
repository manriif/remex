package shuttle

import shuttle.bytecode.Bytecode
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.decode
import shuttle.codec.decodeList
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.value.Value
import shuttle.value.ValueType

public class ShuttleBinary(
    public val code: Bytecode,
    public val constants: List<Value<*>>,
    public val initialized: List<Value<*>>,
    public val uninitialized: List<ValueType<*>>,
    public val imports: List<ValueType<*>>,
    public val exports: List<ValueType<*>>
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
            encodeCollection(value.constants) { encodeValue(it) }
            encodeCollection(value.initialized) { encodeValue(it) }
            encodeCollection(value.uninitialized) { ValueType.encode(it) }
            encodeCollection(value.imports) { ValueType.encode(it) }
            encodeCollection(value.exports) { ValueType.encode(it) }
        }

        override fun Decoder.Scope.decode(): ShuttleBinary = ShuttleBinary(
            code = Bytecode.decode(),
            constants = decodeList { decodeValue() },
            initialized = decodeList { decodeValue() },
            uninitialized = decodeList { ValueType.decode() },
            imports = decodeList { ValueType.decode() },
            exports = decodeList { ValueType.decode() }
        )
    }
}