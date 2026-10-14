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
    public val constants: Array<Value.Primitive<*>>,
    public val locals: Array<ValueType<*>>
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object Codec : Encoder<ShuttleBinary>, Decoder<ShuttleBinary> {

        override fun Encoder.Scope.encode(value: ShuttleBinary) {
            Bytecode.encode(value.code)

            encodeArray(value.constants) { value ->
                ValueType.PrimitiveCodec.encode(value.type)
                value.type.encode(value.value)
            }

            encodeArray(value.locals) { value ->
                ValueType.Codec.encode(value)
            }
        }

        override fun Decoder.Scope.decode(): ShuttleBinary = ShuttleBinary(
            code = Bytecode.decode(),
            constants = decodeArray {
                ValueType.PrimitiveCodec.decode().decodeValue(this)
            },
            locals = decodeArray {
                ValueType.Codec.decode()
            },
        )
    }
}