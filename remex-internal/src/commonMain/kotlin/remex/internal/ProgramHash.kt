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

import remex.internal.codec.encode
import remex.transport.Writer

/**
 * The SHA-256 of a binary, over a canonical form of its values: each after its type, numbers in
 * big-endian, strings as their chars. The server hashes what it decoded itself, so no client can
 * pass a binary off as another. The size of that form weighs the binary.
 */
public class ProgramHash(public val bytes: ByteArray, public val size: Long)

/**
 * Returns the hash of this binary, over a canonical form of its values.
 */
public fun RemexBinary.hash(): ProgramHash {
    val writer = HashWriter()
    RemexBinary.encode(writer, this)

    val size = writer.sha256.length
    return ProgramHash(writer.sha256.digest(), size)
}

private class HashWriter : Writer {

    val sha256 = Sha256()

    private fun write(type: Int, value: Long, size: Int) {
        sha256.update(type.toByte())

        for (shift in (size - 1) * Byte.SIZE_BITS downTo 0 step Byte.SIZE_BITS) {
            sha256.update((value ushr shift).toByte())
        }
    }

    override fun writeBoolean(value: Boolean) = write(0, if (value) 1 else 0, Byte.SIZE_BYTES)

    override fun writeByte(value: Byte) = write(1, value.toLong(), Byte.SIZE_BYTES)

    override fun writeShort(value: Short) = write(2, value.toLong(), Short.SIZE_BYTES)

    override fun writeInt(value: Int) = write(3, value.toLong(), Int.SIZE_BYTES)

    override fun writeLong(value: Long) = write(4, value, Long.SIZE_BYTES)

    override fun writeFloat(value: Float) = write(5, value.toRawBits().toLong(), Int.SIZE_BYTES)

    override fun writeDouble(value: Double) = write(6, value.toRawBits(), Long.SIZE_BYTES)

    override fun writeChar(value: Char) = write(7, value.code.toLong(), Char.SIZE_BYTES)

    override fun writeString(value: String) {
        write(8, value.length.toLong(), Int.SIZE_BYTES)

        value.forEach { char ->
            sha256.update((char.code ushr Byte.SIZE_BITS).toByte())
            sha256.update(char.code.toByte())
        }
    }

    override fun writeByteArray(value: ByteArray) {
        write(9, value.size.toLong(), Int.SIZE_BYTES)
        sha256.update(value)
    }
}
