package shuttle.internal.session

import kotlinx.coroutines.channels.Channel

// How many elements a flow crossing between client and server runs ahead of its collection. Like
// the buffer Kotlin's flowOn adds when a flow changes context, it is the default capacity of a
// buffered channel unless the program buffered the flow otherwise.
public fun crossingCapacity(capacity: Int?): Int = when (capacity) {
    null, Channel.BUFFERED -> BUFFERED_CAPACITY
    else -> capacity
}

// The capacity kotlinx.coroutines gives Channel.BUFFERED by default.
private const val BUFFERED_CAPACITY = 64
