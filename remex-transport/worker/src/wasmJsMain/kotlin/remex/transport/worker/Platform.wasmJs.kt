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
@file:Suppress("UNUSED_PARAMETER")

package remex.transport.worker

/**
 * A string crosses to JS in one call, where each value of an array costs one.
 */
internal actual fun textOf(units: CharArray, size: Int): JsAny =
    units.concatToString(0, size).toJsString()

// Everything goes inside the text, which crosses in one call.
internal actual fun String.beside(): JsAny? = null

internal actual fun ByteArray.beside(): JsAny? = null

/**
 * The bytes that a JS side sent as they were. They cross as a string of one character per byte,
 * in one call, where reading them one by one costs a call each.
 */
internal actual fun JsAny.toByteArray(): ByteArray {
    val text = latin(this)
    return ByteArray(text.length) { text[it].code.toByte() }
}

private fun latin(bytes: JsAny): String = js(
    """(function () {
        var view = new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.length);
        var text = '';
        for (var start = 0; start < view.length; start += 8192) {
            text += String.fromCharCode.apply(null, view.subarray(start, start + 8192));
        }
        return text;
    })()"""
)

internal actual fun Double.highBits(): Int = (toRawBits() ushr Int.SIZE_BITS).toInt()

internal actual fun Double.lowBits(): Int = toRawBits().toInt()

internal actual fun doubleOf(high: Int, low: Int): Double =
    Double.fromBits((high.toLong() shl Int.SIZE_BITS) or (low.toLong() and 0xFFFFFFFFL))

