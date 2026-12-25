/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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