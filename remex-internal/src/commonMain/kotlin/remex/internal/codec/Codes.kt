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

import kotlin.enums.EnumEntries

/**
 * The entries of an enum by their [code], the byte of their own that the wire carries, so that
 * their order stays free. Decoding finds one in a single step.
 *
 * @throws IllegalStateException if two entries have the same code
 */
internal inline fun <reified E : Enum<E>> EnumEntries<E>.byCode(code: (E) -> UByte): Array<E?> {
    val table = arrayOfNulls<E>(UByte.MAX_VALUE.toInt() + 1)

    forEach { entry ->
        val other = table[code(entry).toInt()]

        check(other == null) {
            "${entry.name} has the code ${code(entry)} of ${other?.name}"
        }

        table[code(entry).toInt()] = entry
    }

    return table
}
