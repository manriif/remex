package remex.internal.codec

import remex.transport.Reader
import remex.transport.Writer

@PublishedApi
internal const val PREALLOCATED_ITEMS: Int = 1024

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
 * Decodes a list. Its size is not trusted ahead: the list grows as its items are read, so a forged
 * size fails at the end of the message instead of allocating what it claims.
 */
public inline fun <T> Reader.decodeList(
    decodeItem: Reader.(index: Int) -> T
): List<T> {
    val size = readInt()
    check(size >= 0) { "A list of $size items" }

    val items = ArrayList<T>(minOf(size, PREALLOCATED_ITEMS))

    for (index in 0 until size) {
        items += decodeItem(index)
    }

    return items
}
