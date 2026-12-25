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
package remex.internal.codec

import remex.transport.Reader
import remex.transport.Writer

/**
 * Keeps the values written to it, to read or to write them again later, in the same order. A side
 * encodes values where it holds them and sends them from elsewhere, or keeps what came until it
 * is read.
 *
 * The numbers are kept as ints, without a box, beside the kind of each value. A long takes two
 * ints.
 */
public class ValueBuffer : Writer {

    private var kinds = ByteArray(INITIAL_ROOM)
    private var ints = IntArray(INITIAL_ROOM)
    private var objects = arrayOfNulls<Any>(INITIAL_ROOM)
    private var size = 0
    private var intCount = 0
    private var objectCount = 0

    /**
     * Writes the values kept so far to [writer], each as it was written.
     */
    public fun writeTo(writer: Writer) {
        val reader = reader()

        for (index in 0 until size) {
            when (kinds[index]) {
                BOOLEAN -> writer.writeBoolean(reader.readBoolean())
                BYTE -> writer.writeByte(reader.readByte())
                SHORT -> writer.writeShort(reader.readShort())
                INT -> writer.writeInt(reader.readInt())
                LONG -> writer.writeLong(reader.readLong())
                FLOAT -> writer.writeFloat(reader.readFloat())
                DOUBLE -> writer.writeDouble(reader.readDouble())
                CHAR -> writer.writeChar(reader.readChar())
                STRING -> writer.writeString(reader.readString())
                else -> writer.writeByteArray(reader.readByteArray())
            }
        }
    }

    /**
     * The bytes that the values kept so far take, as an estimate: [slot] for each, more for a
     * string by its length, with [text], and for a byte array by its size, with [array].
     */
    public fun bytes(slot: Int, text: (length: Int) -> Int, array: (size: Int) -> Int): Long {
        var bytes = size.toLong() * slot

        for (index in 0 until objectCount) {
            when (val value = objects[index]) {
                is String -> bytes += text(value.length)
                is ByteArray -> bytes += array(value.size)
            }
        }

        return bytes
    }

    /**
     * Reads the values kept so far, in order, each with the function of its type.
     */
    public fun reader(): Reader = object : Reader {

        private var index = 0
        private var nextInt = 0
        private var nextObject = 0

        private fun kind(kind: Byte) {
            check(index < size) { "The buffer has no more values" }
            check(kinds[index] == kind) { "The value at $index is of another type" }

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

    // The kind is kept apart, since Kotlin/JS cannot tell a Byte from an Int at run time.
    private fun kind(kind: Byte) {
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

    override fun writeBoolean(value: Boolean): Unit = write(BOOLEAN, if (value) 1 else 0)

    override fun writeByte(value: Byte): Unit = write(BYTE, value.toInt())

    override fun writeShort(value: Short): Unit = write(SHORT, value.toInt())

    override fun writeInt(value: Int): Unit = write(INT, value)

    // Its high half, then its low one.
    override fun writeLong(value: Long) {
        write(LONG, (value ushr Int.SIZE_BITS).toInt())
        int(value.toInt())
    }

    override fun writeFloat(value: Float): Unit = write(FLOAT, value.toRawBits())

    // Kept as it is, since its bits are a long, which Kotlin/JS emulates.
    override fun writeDouble(value: Double): Unit = write(DOUBLE, value)

    override fun writeChar(value: Char): Unit = write(CHAR, value.code)

    override fun writeString(value: String): Unit = write(STRING, value)

    override fun writeByteArray(value: ByteArray): Unit = write(BYTE_ARRAY, value)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val INITIAL_ROOM = 16

        const val BOOLEAN: Byte = 0
        const val BYTE: Byte = 1
        const val SHORT: Byte = 2
        const val INT: Byte = 3
        const val LONG: Byte = 4
        const val FLOAT: Byte = 5
        const val DOUBLE: Byte = 6
        const val CHAR: Byte = 7
        const val STRING: Byte = 8
        const val BYTE_ARRAY: Byte = 9
    }
}
