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

import remex.transport.Source

/**
 * Reads the values of a received frame in place, from its bytes.
 *
 * Each read first checks the bytes left, so a hostile peer cannot make the reader allocate more
 * than its frame holds, nor read past it.
 */
internal class FrameSource(
    private val bytes: ByteArray,
    position: Int = 0,
    private val end: Int = bytes.size
) : Source {

    /**
     * Where the next value starts.
     */
    var position: Int = position
        private set

    val remaining: Int
        get() = end - position

    /**
     * Leaves a byte array unread, and tells where its bytes start. They end at [position].
     */
    fun skipByteArray(): Int = take(readSize())

    override fun exhausted(): Boolean = remaining == 0

    override fun readBoolean(): Boolean = when (val value = readByte()) {
        TRUE -> true
        FALSE -> false
        else -> error("Expected a boolean but read $value")
    }

    override fun readByte(): Byte = bytes[take(1)]

    override fun readShort(): Short = readBits(2).toShort()

    override fun readInt(): Int = readVarInt().let { (it ushr 1) xor -(it and 1) }

    override fun readLong(): Long = readVarLong().let { (it ushr 1) xor -(it and 1) }

    override fun readFloat(): Float = Float.fromBits(readBits(4).toInt())

    override fun readDouble(): Double = Double.fromBits(readBits(8))

    override fun readChar(): Char = Char(readShort().toUShort())

    override fun readString(): String {
        val size = readSize()
        val start = take(size)

        return bytes.utf8(start, start + size)
    }

    override fun readByteArray(): ByteArray {
        val size = readSize()
        val start = take(size)

        return bytes.copyOfRange(start, start + size)
    }

    /**
     * An unsigned LEB128 of up to five bytes, the last one carrying the four high bits.
     */
    fun readVarInt(): Int {
        var value = 0

        for (shift in 0..28 step 7) {
            val byte = readByte().toInt()
            value = value or (byte and 0x7F shl shift)

            if (byte and 0x80 == 0) {
                return value
            }
        }

        error("A number longer than five bytes")
    }

    /**
     * An unsigned LEB128 of up to ten bytes.
     */
    fun readVarLong(): Long {
        var value = 0L

        for (shift in 0..63 step 7) {
            val byte = readByte().toInt()
            value = value or ((byte and 0x7F).toLong() shl shift)

            if (byte and 0x80 == 0) {
                return value
            }
        }

        error("A number longer than ten bytes")
    }

    private fun readSize(): Int {
        val size = readVarInt()

        check(size in 0..remaining) {
            "A value of $size bytes overruns its message"
        }

        return size
    }

    // Big-endian.
    private fun readBits(count: Int): Long {
        val start = take(count)
        var value = 0L

        for (index in start until start + count) {
            value = value shl 8 or (bytes[index].toLong() and 0xFF)
        }

        return value
    }

    // Where the next bytes start.
    private fun take(count: Int): Int {
        check(count <= remaining) { "A value overruns its message" }

        val start = position
        position += count

        return start
    }
}
