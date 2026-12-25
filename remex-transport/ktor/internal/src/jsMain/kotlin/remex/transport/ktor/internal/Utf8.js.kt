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

// The decoder and the encoder of the platform cost a call, which a shorter string does not pay
// back.
private const val DECODED_SIZE = 16
internal actual const val ENCODED_LENGTH: Int = 64

// It keeps a byte order mark at the start of a string, which is a char like another there.
private val Decoder: dynamic = js("new TextDecoder('utf-8', { ignoreBOM: true })")
private val Encoder: dynamic = js("new TextEncoder()")

/**
 * A ByteArray is an Int8Array on JS, which the decoder of the platform reads in one call, where
 * the standard library builds the string char by char.
 */
internal actual fun ByteArray.utf8(start: Int, end: Int): String =
    if (end - start < DECODED_SIZE) {
        decodeToString(start, end)
    } else {
        Decoder.decode(asDynamic().subarray(start, end)).unsafeCast<String>()
    }

/**
 * The encoder of the platform fills the bytes of the sink in one call, where the standard library
 * writes a string char by char into an array of its own. A short string is written here, char by
 * char, in place. Both replace a lone surrogate by the replacement char.
 */
internal actual fun FrameSink.writeEncoded(value: String) {
    if (value.length < ENCODED_LENGTH) {
        writeChars(value)
    } else {
        writeWithEncoder(value)
    }
}

// The encoder stops when the next char does not fit, and tells how far it went.
private fun FrameSink.writeWithEncoder(value: String) {
    val length = value.length

    // The size goes first. It is as wide as if each char took a byte, which holds for most
    // strings.
    val width = varLongSize(length.toLong())

    room(MAX_VAR_INT_BYTES + length)

    val start = size + width
    val result = Encoder.encodeInto(value, view(bytes, start))
    val read = result.read.unsafeCast<Int>()
    var written = result.written.unsafeCast<Int>()

    // The chars left, which did not fit in a byte each, take three bytes at most.
    if (read < length) {
        room(MAX_VAR_INT_BYTES + written + 3 * (length - read))

        val rest = Encoder.encodeInto(value.substring(read), view(bytes, start + written))
        written += rest.written.unsafeCast<Int>()
    }

    writeSized(width, written)
}

// A char takes three bytes at most, so the bytes are written in one pass, after a size of one
// byte, which fits most short strings.
private fun FrameSink.writeChars(value: String) {
    val length = value.length

    room(MAX_VAR_INT_BYTES + 3 * length)

    val bytes = bytes
    val start = size + 1
    var end = start
    var index = 0

    while (index < length) {
        val code = value[index++].code

        when {
            code < 0x80 -> bytes[end++] = code.toByte()

            code < 0x800 -> {
                bytes[end++] = (0xC0 or (code shr 6)).toByte()
                bytes[end++] = (0x80 or (code and 0x3F)).toByte()
            }

            code !in 0xD800..0xDFFF -> {
                bytes[end++] = (0xE0 or (code shr 12)).toByte()
                bytes[end++] = (0x80 or (code shr 6 and 0x3F)).toByte()
                bytes[end++] = (0x80 or (code and 0x3F)).toByte()
            }

            code < 0xDC00 && index < length && value[index].code in 0xDC00..0xDFFF -> {
                val point = 0x10000 + (code - 0xD800 shl 10) + (value[index++].code - 0xDC00)

                bytes[end++] = (0xF0 or (point shr 18)).toByte()
                bytes[end++] = (0x80 or (point shr 12 and 0x3F)).toByte()
                bytes[end++] = (0x80 or (point shr 6 and 0x3F)).toByte()
                bytes[end++] = (0x80 or (point and 0x3F)).toByte()
            }

            // A lone surrogate becomes the replacement char, U+FFFD.
            else -> {
                bytes[end++] = 0xEF.toByte()
                bytes[end++] = 0xBF.toByte()
                bytes[end++] = 0xBD.toByte()
            }
        }
    }

    writeSized(width = 1, end - start)
}

// Writes the size of the [written] bytes that follow the [width] bytes left for it, and moves
// them when it takes another width.
private fun FrameSink.writeSized(width: Int, written: Int) {
    val start = size + width
    val actual = varLongSize(written.toLong())

    if (actual != width) {
        val _ = bytes.copyInto(bytes, size + actual, start, start + written)
    }

    writeVarInt(written)
    size += written
}

// The encoder only fills a Uint8Array, which this one is over the same bytes, from the index.
@Suppress("UNUSED_PARAMETER")
private fun view(bytes: ByteArray, start: Int): dynamic =
    js("new Uint8Array(bytes.buffer, bytes.byteOffset + start)")
