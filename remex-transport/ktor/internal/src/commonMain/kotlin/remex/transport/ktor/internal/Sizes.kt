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

internal const val INITIAL_CAPACITY = 128
internal const val MAX_VAR_INT_BYTES = 5

// A number in LEB128 takes groups of seven bits, each with a flag telling that another follows.
internal const val GROUP_BITS = 7
internal const val GROUP_MASK = 0x7F
internal const val MORE = 0x80

internal const val TRUE: Byte = 1
internal const val FALSE: Byte = 0

/**
 * Returns how many bytes a number takes in unsigned LEB128.
 */
internal fun varLongSize(value: Long): Int =
    maxOf(1, (Long.SIZE_BITS + 6 - value.countLeadingZeroBits()) / 7)