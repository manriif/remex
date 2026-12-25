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
package remex.internal.session

import remex.internal.codec.Codec
import remex.transport.Reader
import remex.transport.Writer

/**
 * Why a server refused a client at the handshake. The client sends no names, so an entry of the
 * client is told by its place in the lists it sent, and the client names it.
 */
public sealed class Refusal {

    /**
     * A reason the server words itself, about what it knows: the protocol or the services.
     */
    public class Reason(public val text: String) : Refusal()

    /**
     * A function the server offers with no such receiver, name and wire types.
     */
    public class Function(public val service: Short, public val function: Int) : Refusal()

    /**
     * A fault the server does not offer, with that name and that model.
     *
     * @property service the place of the service of the fault
     * @property fault the place of the fault in its service
     */
    public class Fault(public val service: Short, public val fault: Int) : Refusal()

    /**
     * A known ancestor of a fault, which the server lacks or moved after another one.
     *
     * @property service the place of the service of the fault
     * @property fault the place of the fault in its service
     * @property ancestorService the place of the service of the ancestor
     * @property ancestor the place of the ancestor in its service
     */
    public class Ancestor(
        public val service: Short,
        public val fault: Int,
        public val ancestorService: Short,
        public val ancestor: Short
    ) : Refusal()

    /**
     * A model whose fields the server lacks, or holds in another order.
     *
     * @property service the place of the service of the model
     * @property model the place of the model in its service
     */
    public class Model(public val service: Short, public val model: Int) : Refusal()

    /**
     * A composite the server does not declare, with that type, mapper and transfer.
     *
     * @property service the place of the service of the composite
     * @property composite the place of the composite in its service
     */
    public class Composite(public val service: Short, public val composite: Int) : Refusal()

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<Refusal> {

        private const val REASON: Byte = 0
        private const val FUNCTION: Byte = 1
        private const val FAULT: Byte = 2
        private const val ANCESTOR: Byte = 3
        private const val MODEL: Byte = 4
        private const val COMPOSITE: Byte = 5

        override fun Writer.encode(value: Refusal) {
            when (value) {
                is Reason -> {
                    writeByte(REASON)
                    writeString(value.text)
                }

                is Function -> {
                    writeByte(FUNCTION)
                    writeShort(value.service)
                    writeInt(value.function)
                }

                is Fault -> {
                    writeByte(FAULT)
                    writeShort(value.service)
                    writeInt(value.fault)
                }

                is Ancestor -> {
                    writeByte(ANCESTOR)
                    writeShort(value.service)
                    writeInt(value.fault)
                    writeShort(value.ancestorService)
                    writeShort(value.ancestor)
                }

                is Model -> {
                    writeByte(MODEL)
                    writeShort(value.service)
                    writeInt(value.model)
                }

                is Composite -> {
                    writeByte(COMPOSITE)
                    writeShort(value.service)
                    writeInt(value.composite)
                }
            }
        }

        override fun Reader.decode(): Refusal = when (val kind = readByte()) {
            REASON -> Reason(readString())
            FUNCTION -> Function(readShort(), readInt())
            FAULT -> Fault(readShort(), readInt())
            ANCESTOR -> Ancestor(readShort(), readInt(), readShort(), readShort())
            MODEL -> Model(readShort(), readInt())
            COMPOSITE -> Composite(readShort(), readInt())
            else -> error("Unknown refusal $kind")
        }
    }
}
