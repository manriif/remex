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
package remex.server.service

import remex.adapter.LeafReader
import remex.annotation.RemexGeneratedApi

/**
 * The order of a comparable type whose values cross as leaves, a composite or a model, like
 * Kotlin's `compareTo`. Its values are read back from their leaves, then compared.
 */
@RemexGeneratedApi
public class ValueOrder<T>(
    private val read: (leaves: LeafReader) -> T,
    private val comparator: Comparator<in T>
) {

    /**
     * Reads the right value, then the left one, like a binary operation pops them.
     */
    internal fun compare(leaves: LeafReader): Int {
        val right = read(leaves)
        val left = read(leaves)

        return comparator.compare(left, right)
    }

    /**
     * The rank of each value among them, equal values sharing one, a missing value none.
     */
    internal fun ranks(leaves: List<LeafReader?>): List<Int?> {
        val values = leaves.withIndex().mapNotNull { [index, reader] ->
            reader?.let { IndexedValue(index, read(it)) }
        }

        val sorted = values.sortedWith { first, second ->
            comparator.compare(first.value, second.value)
        }

        val ranks = arrayOfNulls<Int>(leaves.size)
        var rank = 0

        sorted.forEachIndexed { position, [index, value] ->
            if (position > 0 && comparator.compare(sorted[position - 1].value, value) != 0) {
                rank++
            }

            ranks[index] = rank
        }

        return ranks.asList()
    }
}
