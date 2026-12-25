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

/**
 * The standard library builds a string char by char through a builder. An ASCII string, a char
 * per byte, is made from its chars at once.
 */
internal actual fun ByteArray.utf8(start: Int, end: Int): String {
    val chars = CharArray(end - start)

    for (index in start until end) {
        val byte = this[index].toInt()

        if (byte < 0) {
            return decodeToString(start, end)
        }

        chars[index - start] = Char(byte)
    }

    return chars.concatToString()
}

// The standard library encodes char by char too, into an array of its own, so the pass of the
// sink writes any ASCII string.
internal actual const val ENCODED_LENGTH: Int = Int.MAX_VALUE

// A string is laid out like the byte array of its UTF-8 bytes.
internal actual fun FrameSink.writeEncoded(value: String) =
    writeByteArray(value.encodeToByteArray())
