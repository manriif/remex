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

import remex.transport.Reader
import remex.transport.Writer

// Values read back in the order they were written, like the message of a transport.
internal class Message : Writer, Reader {

    private val values = ArrayDeque<Any>()

    override fun writeBoolean(value: Boolean) = values.addLast(value)

    override fun writeByte(value: Byte) = values.addLast(value)

    override fun writeShort(value: Short) = values.addLast(value)

    override fun writeInt(value: Int) = values.addLast(value)

    override fun writeLong(value: Long) = values.addLast(value)

    override fun writeFloat(value: Float) = values.addLast(value)

    override fun writeDouble(value: Double) = values.addLast(value)

    override fun writeChar(value: Char) = values.addLast(value)

    override fun writeString(value: String) = values.addLast(value)

    override fun writeByteArray(value: ByteArray) = values.addLast(value)

    override fun readBoolean(): Boolean = next()

    override fun readByte(): Byte = next()

    override fun readShort(): Short = next()

    override fun readInt(): Int = next()

    override fun readLong(): Long = next()

    override fun readFloat(): Float = next()

    override fun readDouble(): Double = next()

    override fun readChar(): Char = next()

    override fun readString(): String = next()

    override fun readByteArray(): ByteArray = next()

    private inline fun <reified T> next(): T {
        val value = checkNotNull(values.removeFirstOrNull()) { "Read past the end" }
        return value as T
    }
}
