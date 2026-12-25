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
 * What follows the elements of a StreamElements message. The code of a status is its encoding,
 * whatever its place, so a new status takes the next free code, and a code never changes once
 * released.
 *
 * @property code the byte that encodes the status, unique among them
 */
public enum class StreamStatus(public val code: UByte) {

    // More elements may come
    Open(0u),

    End(1u),

    // Followed by the fault of the failure
    Failed(2u);

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<StreamStatus> {

        private val byCode = entries.byCode { it.code }

        override fun Writer.encode(value: StreamStatus): Unit = writeByte(value.code.toByte())

        /**
         * @throws IllegalStateException if no status has the code
         */
        override fun Reader.decode(): StreamStatus {
            val code = readByte().toUByte()
            return byCode[code.toInt()]
                ?: throw IllegalStateException("Unknown stream status $code")
        }
    }
}
