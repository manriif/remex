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

import remex.transport.Source

private const val LOW_BITS = 0xFFFFFFFFL

/**
 * Reads the values of a received message from its text, each checked against the kind that it is
 * read as. A string or a byte array that rode beside the text is taken in the order it was
 * written.
 */
internal class TextSource(message: JsAny) : Source {

    private val beside: JsArray<JsAny?>? =
        if (isString(message)) null else message.unsafeCast<JsArray<JsAny?>>()

    private val text: String = stringOf(beside?.get(0) ?: message)
    private var position = 0
    private var nextBeside = 1

    override fun exhausted(): Boolean = position == text.length

    private fun unit(): Int {
        check(position < text.length) { "The message has no more values" }
        return text[position++].code
    }

    // The number of the next value, which must be of the kind.
    private fun value(expected: Int): Int {
        var unit = unit()
        val kind = unit ushr FIRST_BITS and KIND_MASK

        if (kind != expected) {
            mismatch(expected, kind)
        }

        var number = unit and FIRST_PAYLOAD
        var shift = FIRST_BITS

        while (unit and MORE != 0) {
            unit = unit()
            number = number or (unit and PAYLOAD shl shift)
            shift += PAYLOAD_BITS
        }

        return number
    }

    // The second half of a value.
    private fun number(): Int {
        var number = 0
        var shift = 0

        do {
            val unit = unit()

            number = number or (unit and PAYLOAD shl shift)
            shift += PAYLOAD_BITS
        } while (unit and MORE != 0)

        return number
    }

    private fun mismatch(expected: Int, kind: Int): Nothing {
        val read = KindNames.getOrElse(kind) { "unknown value" }
        error("Expected a ${KindNames[expected]} but read a $read")
    }

    private fun unsigned(value: Int): Int = (value ushr 1) xor -(value and 1)

    // The units of a string or of a byte array of the text.
    private fun taken(count: Int): Int {
        check(count in 0..text.length - position) { "A value overruns its message" }

        val start = position
        position += count

        return start
    }

    private fun riding(): JsAny {
        val value = beside?.let { if (nextBeside < it.length) it[nextBeside++] else null }
        return checkNotNull(value) { "The message holds no more values beside its text" }
    }

    // The kind of the next value, when it is one of the two.
    private fun kind(inside: Int, beside: Int): Int {
        check(position < text.length) { "The message has no more values" }

        val kind = text[position].code ushr FIRST_BITS and KIND_MASK

        if (kind != inside && kind != beside) {
            mismatch(inside, kind)
        }

        return kind
    }

    override fun readBoolean(): Boolean = value(BOOLEAN) != 0

    override fun readByte(): Byte = unsigned(value(BYTE)).toByte()

    override fun readShort(): Short = unsigned(value(SHORT)).toShort()

    override fun readInt(): Int = unsigned(value(INT))

    override fun readLong(): Long {
        val high = unsigned(value(LONG)).toLong()
        return (high shl Int.SIZE_BITS) or (number().toLong() and LOW_BITS)
    }

    override fun readFloat(): Float = Float.fromBits(value(FLOAT))

    override fun readDouble(): Double {
        val high = value(DOUBLE)
        return doubleOf(high, number())
    }

    override fun readChar(): Char = value(CHAR).toChar()

    override fun readString(): String {
        if (kind(STRING, STRING_BESIDE) == STRING) {
            val length = value(STRING)
            val start = taken(length)

            return text.substring(start, start + length)
        }

        val _ = value(STRING_BESIDE)
        val value = riding()

        check(isString(value)) { "Expected a string beside the text" }
        return stringOf(value)
    }

    override fun readByteArray(): ByteArray {
        if (kind(BYTES, BYTES_BESIDE) == BYTES) {
            val size = value(BYTES)
            val start = taken(size)

            return ByteArray(size) { text[start + it].code.toByte() }
        }

        val _ = value(BYTES_BESIDE)
        val value = riding()

        check(isInt8Array(value)) { "Expected a byte array beside the text" }
        return value.toByteArray()
    }
}
