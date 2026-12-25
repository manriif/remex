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

// A string longer than this rides beside the text, which the browser copies faster than this
// side reads its characters.
private const val INLINE_LENGTH = 64

/**
 * A CharArray is a Uint16Array on JS, read in slices that a call takes as its arguments.
 */
internal actual fun textOf(units: CharArray, size: Int): JsAny =
    text(units.unsafeCast<JsAny>(), size)

private fun text(units: JsAny, size: Int): JsAny = js(
    """(function () {
        var text = '';
        for (var start = 0; start < size; start += 8192) {
            var end = Math.min(size, start + 8192);
            text += String.fromCharCode.apply(null, units.subarray(start, end));
        }
        return text;
    })()"""
)

internal actual fun String.beside(): JsAny? = if (length > INLINE_LENGTH) toJsString() else null

/**
 * A ByteArray is an Int8Array on JS, which the message clones as it posts it.
 */
internal actual fun ByteArray.beside(): JsAny? = unsafeCast<JsAny>()

/**
 * The received array is a clone of its own, so it is kept as it is.
 */
internal actual fun JsAny.toByteArray(): ByteArray = unsafeCast<ByteArray>()

// One double and its two halves over the same bytes.
private val Bits: dynamic = js(
    """(function () {
        var double = new Float64Array(1);
        return { double: double, halves: new Int32Array(double.buffer) };
    })()"""
)

// The place of the high half, which follows the byte order of the machine.
private val High: Int = run {
    Bits.double[0] = -1.0

    val second: Int = Bits.halves[1]
    if (second != 0) 1 else 0
}

private val Low: Int = 1 - High

internal actual fun Double.highBits(): Int {
    Bits.double[0] = this

    val high: Int = Bits.halves[High]
    return high
}

internal actual fun Double.lowBits(): Int {
    Bits.double[0] = this

    val low: Int = Bits.halves[Low]
    return low
}

internal actual fun doubleOf(high: Int, low: Int): Double {
    Bits.halves[High] = high
    Bits.halves[Low] = low

    val double: Double = Bits.double[0]
    return double
}
