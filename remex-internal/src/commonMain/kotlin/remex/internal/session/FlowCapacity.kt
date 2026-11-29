package remex.internal.session

import kotlinx.coroutines.channels.Channel

/**
 * Returns how many elements a flow that crosses between client and server runs ahead of its
 * collection. Like the buffer Kotlin's flowOn adds when a flow changes context, it is the window
 * of the connection  unless the program buffered the flow otherwise.
 */
public fun crossingCapacity(capacity: Int?, window: Int): Int = when (capacity) {
    null, Channel.BUFFERED -> window
    else -> capacity
}
