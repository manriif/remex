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

import remex.transport.Source

/**
 * Reads the values of a sent message, in order. A value read as another kind fails.
 */
internal class MemorySource(message: MemorySink) : Source {

    private val kinds = message.kinds
    private val ints = message.ints
    private val objects = message.objects
    private val size = message.size

    private var index = 0
    private var nextInt = 0
    private var nextObject = 0

    override fun exhausted(): Boolean = index == size

    private fun kind(kind: Byte) {
        check(index < size) { "The message has no more values" }

        check(kinds[index] == kind) {
            "Expected a ${KindNames[kind.toInt()]} but read a ${KindNames[kinds[index].toInt()]}"
        }

        index++
    }

    private fun int(kind: Byte): Int {
        kind(kind)
        return ints[nextInt++]
    }

    private fun value(kind: Byte): Any? {
        kind(kind)
        return objects[nextObject++]
    }

    override fun readBoolean(): Boolean = int(BOOLEAN) != 0

    override fun readByte(): Byte = int(BYTE).toByte()

    override fun readShort(): Short = int(SHORT).toShort()

    override fun readInt(): Int = int(INT)

    override fun readLong(): Long {
        val high = int(LONG).toLong()
        return (high shl Int.SIZE_BITS) or (ints[nextInt++].toLong() and 0xFFFFFFFFL)
    }

    override fun readFloat(): Float = Float.fromBits(int(FLOAT))

    override fun readDouble(): Double = value(DOUBLE) as Double

    override fun readChar(): Char = int(CHAR).toChar()

    override fun readString(): String = value(STRING) as String

    override fun readByteArray(): ByteArray = value(BYTE_ARRAY) as ByteArray
}
