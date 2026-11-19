package shuttle.internal

import shuttle.internal.bytecode.Bytecode
import shuttle.internal.codec.Decoder
import shuttle.internal.codec.Encoder
import shuttle.internal.codec.decode
import shuttle.internal.codec.decodeList
import shuttle.internal.codec.encode
import shuttle.internal.codec.encodeCollection
import shuttle.internal.session.ProgramLayouts
import shuttle.internal.value.Value
import shuttle.internal.value.ValueType
import shuttle.transport.Reader
import shuttle.transport.Writer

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