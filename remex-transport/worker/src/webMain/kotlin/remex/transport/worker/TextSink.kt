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
package remex.transport.worker

import remex.transport.Sink
import remex.utils.closeable.UnsafeCloseableScope

// 32 bits in units of 14, or of 10 then 14.
private const val MAX_NUMBER_UNITS = 3

/**
 * Writes the values of a message into one text, as units of 16 bits. The browser copies a text in
 * one go, where it clones each value of an array, and a text crosses from Wasm to JS in one call.
 *
 * The first unit of a value holds its kind and the low 10 bits of its number. The next units hold
 * 14 bits each, low bits first. A flag on a unit tells that another follows, so no unit is half
 * of a surrogate pair, and a small number takes one unit with its kind. A long and a double are
 * their two halves. A string and a byte array follow their length, unless the platform holds them
 * better as they are: they then ride beside the text, in the order they were written. It is
 * closed once the message is sent.
 *
 * @param room how many units it has room for at first
 */
internal class TextSink(room: Int) :
    Sink,
    UnsafeCloseableScope() {

    private var units = CharArray(room)
    private var beside: JsArray<JsAny?>? = null

    /**
     * How many units were written.
     */
    var size = 0
        private set

    /**
     * The message to post: the text, alone or followed by what rides beside it.
     */
    fun toMessage(): JsAny {
        val text = textOf(units, size)
        return beside?.also { it[0] = text } ?: text
    }

    private fun room(count: Int) {
        if (size + count > units.size) {
            units = units.copyOf(maxOf(units.size * 2, size + count))
        }
    }

    // The kind of a value with the 32 bits of its number, which is small most of the time.
    private fun value(kind: Int, number: Int) {
        ensureNotClosed { "The message was already sent" }
        room(MAX_NUMBER_UNITS)

        var rest = number ushr FIRST_BITS
        var unit = (kind shl FIRST_BITS) or (number and FIRST_PAYLOAD)

        while (rest != 0) {
            units[size++] = (unit or MORE).toChar()
            unit = rest and PAYLOAD
            rest = rest ushr PAYLOAD_BITS
        }

        units[size++] = unit.toChar()
    }

    // The 32 bits of the second half of a value.
    private fun number(number: Int) {
        var rest = number

        room(MAX_NUMBER_UNITS)

        while (rest ushr PAYLOAD_BITS != 0) {
            units[size++] = (rest and PAYLOAD or MORE).toChar()
            rest = rest ushr PAYLOAD_BITS
        }

        units[size++] = rest.toChar()
    }

    // The sign goes to the low bit, so that a small negative number stays short.
    private fun signed(value: Int): Int = (value shl 1) xor (value shr Int.SIZE_BITS - 1)

    // The first place is the one of the text.
    private fun beside(value: JsAny) {
        val beside = beside ?: JsArray<JsAny?>().also { beside = it }
        beside[maxOf(beside.length, 1)] = value
    }

    override fun writeBoolean(value: Boolean) = value(BOOLEAN, if (value) 1 else 0)

    override fun writeByte(value: Byte) = value(BYTE, signed(value.toInt()))

    override fun writeShort(value: Short) = value(SHORT, signed(value.toInt()))

    override fun writeInt(value: Int) = value(INT, signed(value))

    override fun writeLong(value: Long) {
        value(LONG, signed((value ushr Int.SIZE_BITS).toInt()))
        number(value.toInt())
    }

    override fun writeFloat(value: Float) = value(FLOAT, value.toRawBits())

    override fun writeDouble(value: Double) {
        value(DOUBLE, value.highBits())
        number(value.lowBits())
    }

    override fun writeChar(value: Char) = value(CHAR, value.code)

    override fun writeString(value: String) {
        val riding = value.beside()

        if (riding != null) {
            value(STRING_BESIDE, 0)
            return beside(riding)
        }

        value(STRING, value.length)
        room(value.length)

        val _ = value.toCharArray(units, size)
        size += value.length
    }

    override fun writeByteArray(value: ByteArray) {
        val riding = value.beside()

        if (riding != null) {
            value(BYTES_BESIDE, 0)
            return beside(riding)
        }

        value(BYTES, value.size)
        room(value.size)

        for (byte in value) {
            units[size++] = (byte.toInt() and BYTE_MASK).toChar()
        }
    }
}
