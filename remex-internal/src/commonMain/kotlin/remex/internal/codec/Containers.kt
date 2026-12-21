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
