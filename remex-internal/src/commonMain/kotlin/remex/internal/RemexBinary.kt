package remex.internal

import remex.internal.bytecode.Bytecode
import remex.internal.codec.Codec
import remex.internal.codec.decode
import remex.internal.codec.decodeList
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.session.ProgramLayouts
import remex.internal.value.Value
import remex.internal.value.ValueType
import remex.transport.Reader
import remex.transport.Writer

/**
 * A compiled program, as the client installs it on the server.
 *
 * @property code the instructions of the program
 * @property constants the constants that the instructions load
 * @property locals the type of each local
 * @property layouts how the values of the program cross
 */
public class RemexBinary(
    public val code: Bytecode,
    public val constants: List<Value<*>>,
    public val locals: List<ValueType<*>>,
    public val layouts: ProgramLayouts
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<RemexBinary> {

        override fun Writer.encode(value: RemexBinary) {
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

        override fun Reader.decode(): RemexBinary = RemexBinary(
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