package shuttle

import shuttle.bytecode.Bytecode
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.codec.decode
import shuttle.codec.decodeList
import shuttle.codec.encode
import shuttle.codec.encodeCollection
import shuttle.session.ProgramLayouts
import shuttle.transport.Reader
import shuttle.transport.Writer
import shuttle.value.Value
import shuttle.value.ValueType

public class ShuttleBinary(
    public val code: Bytecode,
    public val constants: List<Value<*>>,
    public val locals: List<ValueType<*>>,
    public val layouts: ProgramLayouts
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object Codec : Encoder<ShuttleBinary>, Decoder<ShuttleBinary> {

        override fun Writer.encode(value: ShuttleBinary) {
            Bytecode.encode(value.code)

            encodeCollection(value.constants) { value ->
                ValueType.BuiltinCodec.encode(value.type)
                value.type.encode(value.value)
            }

            encodeCollection(value.locals) { value ->
                ValueType.Codec.encode(value)
            }

            ProgramLayouts.encode(value.layouts)
        }

        override fun Reader.decode(): ShuttleBinary = ShuttleBinary(
            code = Bytecode.decode(),
            constants = decodeList {
                ValueType.BuiltinCodec.decode().decodeValue(this)
            },
            locals = decodeList {
                ValueType.Codec.decode()
            },
            layouts = ProgramLayouts.decode()
        )
    }
}