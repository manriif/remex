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

/**
 * The first [size] units as a JS string.
 */
internal expect fun textOf(units: CharArray, size: Int): JsAny

/**
 * The string as the value that rides beside the text of its message, or `null` where it costs
 * less inside the text.
 */
internal expect fun String.beside(): JsAny?

/**
 * The bytes as the value that rides beside the text of their message, or `null` where they cost
 * less inside the text.
 */
internal expect fun ByteArray.beside(): JsAny?

/**
 * The bytes of an Int8Array that rode beside the text of its message.
 */
internal expect fun JsAny.toByteArray(): ByteArray

/**
 * The high half of the bits of the double, read without a long, which Kotlin/JS emulates.
 */
internal expect fun Double.highBits(): Int

/**
 * The low half of the bits of the double.
 */
internal expect fun Double.lowBits(): Int

/**
 * The double of the two halves of its bits.
 */
internal expect fun doubleOf(high: Int, low: Int): Double

