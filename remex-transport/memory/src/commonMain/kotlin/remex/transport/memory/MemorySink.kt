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
package remex.transport.memory

import remex.transport.Sink
import remex.utils.closeable.UnsafeCloseableScope

/**
 * Collects the values of a message, without boxing the numbers: the kind of each value, the
 * numbers as ints, and the other values as they are. A long takes two ints. It is closed once the
 * message is sent, and is then the message that the other side reads.
 *
 * @param kinds how many values it has room for at first
 * @param ints how many ints it has room for at first
 * @param objects how many other values it has room for at first
 */
internal class MemorySink(kinds: Int, ints: Int, objects: Int) :
    Sink,
    UnsafeCloseableScope() {

    var kinds = ByteArray(kinds)
        private set

    var ints = IntArray(ints)
        private set

    var objects = arrayOfNulls<Any>(objects)
        private set

    /**
     * How many values were written.
     */
    var size = 0
        private set

    var intCount = 0
        private set

    var objectCount = 0
        private set

    private fun kind(kind: Byte) {
        ensureNotClosed { "The message was already sent" }

        if (size == kinds.size) {
            kinds = kinds.copyOf(size * 2)
        }

        kinds[size++] = kind
    }

    private fun int(value: Int) {
        if (intCount == ints.size) {
            ints = ints.copyOf(intCount * 2)
        }

        ints[intCount++] = value
    }

    private fun write(kind: Byte, value: Int) {
        kind(kind)
        int(value)
    }

    private fun write(kind: Byte, value: Any) {
        kind(kind)

        if (objectCount == objects.size) {
            objects = objects.copyOf(objectCount * 2)
        }

        objects[objectCount++] = value
    }

    override fun writeBoolean(value: Boolean) = write(BOOLEAN, if (value) 1 else 0)

    override fun writeByte(value: Byte) = write(BYTE, value.toInt())

    override fun writeShort(value: Short) = write(SHORT, value.toInt())

    override fun writeInt(value: Int) = write(INT, value)

    // Its high half, then its low one.
    override fun writeLong(value: Long) {
        write(LONG, (value ushr Int.SIZE_BITS).toInt())
        int(value.toInt())
    }

    override fun writeFloat(value: Float) = write(FLOAT, value.toRawBits())

    // Kept as it is, since its bits are a long, which Kotlin/JS emulates.
    override fun writeDouble(value: Double) = write(DOUBLE, value)

    override fun writeChar(value: Char) = write(CHAR, value.code)

    override fun writeString(value: String) = write(STRING, value)

    override fun writeByteArray(value: ByteArray) = write(BYTE_ARRAY, value)
}
