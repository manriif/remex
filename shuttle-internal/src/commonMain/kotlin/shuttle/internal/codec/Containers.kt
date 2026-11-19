package shuttle.internal.codec

import shuttle.transport.Reader
import shuttle.transport.Writer

public fun <T> Writer.encodeCollection(
    collection: Collection<T>,
    encodeItem: Writer.(T) -> Unit
) {
    writeInt(collection.size)

    collection.forEach { item ->
        encodeItem(item)
    }
}

public fun <T> Reader.decodeList(
    decodeItem: Reader.(index: Int) -> T
): List<T> = List(readInt()) { index ->
    decodeItem(index)
}
