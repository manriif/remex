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
package remex.transport.ktor.internal

import remex.transport.Sink
import remex.utils.closeable.UnsafeCloseableScope

private const val MAX_VAR_LONG_BYTES = 10

/**
 * Writes the values of a message as the bytes of one frame, without their types. It is closed
 * once the message is sent.
 *
 * Ints and longs take zigzag LEB128, since most are small. Other numbers are big-endian in fixed
 * width, a char is its code, a string is in UTF-8, and a byte array follows its size. A lone
 * surrogate, which UTF-8 cannot carry, is replaced as `encodeToByteArray` replaces it on the
 * platform.
 */
internal class FrameSink(capacity: Int = INITIAL_CAPACITY) :
    Sink,
    UnsafeCloseableScope() {

    /**
     * The bytes of the message: the first [size] are written, the others are room, see [room].
     */
    var bytes = ByteArray(capacity)
        private set

    /**
     * How many bytes are written. The encoder of a platform moves it past what it wrote.
     */
    var size = 0

    // The bytes written, without a copy when they fill the capacity.
    fun toByteArray(): ByteArray = if (size == bytes.size) bytes else bytes.copyOf(size)

    /**
     * The bytes written, then [count] as the trailer of a message frame, in an array of their
     * exact size: the one copy that a message costs, and none when the sink has that size.
     */
    fun toMessage(count: Long): ByteArray {
        val groups = varLongSize(count)
        val end = size + groups
        val frame = if (end == bytes.size) bytes else bytes.copyOf(end)

        // The highest bits first, without the flag, so that a reader coming from the end stops
        // there.
        for (group in groups - 1 downTo 0) {
            val bits = (count ushr group * GROUP_BITS).toInt() and GROUP_MASK
            val flag = if (group == groups - 1) 0 else MORE

            frame[frame.size - 1 - group] = (bits or flag).toByte()
        }

        return frame
    }

    override fun writeBoolean(value: Boolean) = writeByte(if (value) TRUE else FALSE)

    override fun writeByte(value: Byte) {
        room(1)
        bytes[size++] = value
    }

    override fun writeShort(value: Short) = writeBits(value.toLong(), 2)

    override fun writeInt(value: Int) = writeVarInt((value shl 1) xor (value shr 31))

    override fun writeLong(value: Long) = writeVarLong((value shl 1) xor (value shr 63))

    override fun writeFloat(value: Float) = writeBits(value.toRawBits().toLong(), 4)

    override fun writeDouble(value: Double) = writeBits(value.toRawBits(), 8)

    override fun writeChar(value: Char) = writeBits(value.code.toLong(), 2)

    // A short string is most often ASCII, a byte per char, which one pass writes in place. A
    // longer one, or one with another char, goes to the encoder of the platform.
    override fun writeString(value: String) {
        val length = value.length

        if (length < ENCODED_LENGTH) {
            val start = size
            var index = 0

            writeVarInt(length)
            room(length)

            while (index < length) {
                val code = value[index].code

                if (code >= 0x80) {
                    break
                }

                bytes[size++] = code.toByte()
                index++
            }

            if (index == length) {
                return
            }

            size = start
        }

        writeEncoded(value)
    }

    override fun writeByteArray(value: ByteArray) {
        writeVarInt(value.size)
        write(value)
    }

    fun write(value: ByteArray) {
        room(value.size)
        value.copyInto(bytes, size)
        size += value.size
    }

    // An unsigned LEB128: seven bits per byte, low bits first, the high bit set on all but the
    // last. An int is written as one, since Kotlin/JS emulates the arithmetic of a long.
    fun writeVarInt(value: Int) {
        var remaining = value

        room(MAX_VAR_INT_BYTES)

        while (remaining and 0x7F.inv() != 0) {
            put(remaining and 0x7F or 0x80)
            remaining = remaining ushr 7
        }

        put(remaining)
    }

    fun writeVarLong(value: Long) {
        var remaining = value

        room(MAX_VAR_LONG_BYTES)

        while (remaining and 0x7FL.inv() != 0L) {
            put((remaining and 0x7F or 0x80).toInt())
            remaining = remaining ushr 7
        }

        put(remaining.toInt())
    }

    private fun writeBits(value: Long, count: Int) {
        room(count)

        for (shift in count - 1 downTo 0) {
            bytes[size++] = (value ushr shift * 8).toByte()
        }
    }

    // After room reserved the bytes.
    private fun put(byte: Int) {
        bytes[size++] = byte.toByte()
    }

    /**
     * Makes room for [count] more bytes after the [size] written.
     */
    fun room(count: Int) {
        ensureNotClosed { "The message was already sent" }

        if (size + count > bytes.size) {
            bytes = bytes.copyOf(maxOf(bytes.size * 2, size + count))
        }
    }
}
