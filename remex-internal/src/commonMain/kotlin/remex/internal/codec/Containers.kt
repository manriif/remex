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

import remex.transport.Reader
import remex.transport.Writer

/**
 * How many items a decoded collection has room for at first. The size that a message tells is not
 * trusted ahead: the collection grows as its items are read, so a forged size fails at the end of
 * the message instead of allocating what it claims.
 */
public const val PREALLOCATED_ITEMS: Int = 1024

/**
 * Encodes a collection: its size, then each item with [encodeItem].
 */
public inline fun <T> Writer.encodeCollection(
    collection: Collection<T>,
    encodeItem: Writer.(T) -> Unit
) {
    writeInt(collection.size)

    collection.forEach { item ->
        encodeItem(item)
    }
}

/**
 * Reads the size of a collection, which is never negative.
 */
public fun Reader.readSize(): Int {
    val size = readInt()
    check(size >= 0) { "A collection of $size items" }

    return size
}

/**
 * Decodes a list, which grows as its items are read, see [PREALLOCATED_ITEMS].
 */
public inline fun <T> Reader.decodeList(
    decodeItem: Reader.(index: Int) -> T
): List<T> {
    val size = readSize()
    val items = ArrayList<T>(minOf(size, PREALLOCATED_ITEMS))

    for (index in 0 until size) {
        items += decodeItem(index)
    }

    return items
}
