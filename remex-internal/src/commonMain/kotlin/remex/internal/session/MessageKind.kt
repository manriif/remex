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
import remex.internal.codec.byCode
import remex.transport.Reader
import remex.transport.Writer

/**
 * The kind of a message, its first field after the handshake. The code of a kind is its encoding,
 * whatever its place, so a new kind takes the next free code, and a code never changes once
 * released.
 *
 * @property code the byte that encodes the kind, unique among them
 */
public enum class MessageKind(public val code: UByte) {

    // Client to server, a program by its binary when the server asked for binaries, by its hash
    // otherwise, then its binary if the server misses that hash
    Install(0u),
    Binary(1u),
    Invoke(2u),
    Collect(3u),
    Cancel(4u),
    Release(5u),

    // Client to server, elements of a flow the server opened, then whether it ended
    StreamElements(6u),

    // Client to server, elements a collector took, then whether the last one failed
    CollectorAck(7u),

    // Client to server, the result of a call of a callback, or the fault it failed with
    CallbackReply(8u),

    // Server to client
    Echo(9u),
    Executed(10u),
    Failed(11u),
    Aborted(12u),
    Crashed(13u),

    // Server to client, the name of the limit of the session the invocation went over
    Limited(14u),

    // Server to client, a program whose hash the server misses, so the client sends its binary.
    // Its id is the identifier of the program, not of an invocation.
    ProgramMissing(15u),

    // Server to client, about the flows and collectors of the client
    StreamOpen(16u),
    StreamRequest(17u),
    StreamClose(18u),
    CollectorEmit(19u),

    // Server to client, a call of a callback of the client, with its values
    CallbackCall(20u),

    // Server to client, the answer to a Release once the resource was closed. Its id is the one
    // the release came with, not the one of an invocation.
    Released(21u);

    ///////////////////////////////////////////////////////////////////////////
    // Codec
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<MessageKind> {

        private val byCode = entries.byCode { it.code }

        override fun Writer.encode(value: MessageKind): Unit = writeByte(value.code.toByte())

        /**
         * @throws IllegalStateException if no kind has the code
         */
        override fun Reader.decode(): MessageKind {
            val code = readByte().toUByte()
            return byCode[code.toInt()] ?: throw IllegalStateException("Unknown message kind $code")
        }
    }
}
