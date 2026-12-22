package remex.client.stream

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.FlowCollector

/**
 * Lets the server run up to [capacity] elements ahead of this collector, like Kotlin's `buffer`
 * does for a flow.
 *
 * A collector that a function or a program emits into takes each element before the `emit` of the
 * server returns, which is a round trip per element. A buffered one gets the elements in batches,
 * while the server goes on:
 *
 * ```kotlin
 * val progress = FlowCollector<Int> { percent -> println("$percent %") }
 *
 * client.export(notebook, progress.buffered())
 * ```
 *
 * The collector still takes the elements one at a time, in their order, and the call returns once
 * it took them all. An exception of the collector ends the call, where the `emit` of the server
 * throws it for a collector that is not buffered.
 *
 * @param capacity how far the server runs ahead: `Channel.BUFFERED` for the window of the
 * connection, `Channel.UNLIMITED` for no bound, `Channel.RENDEZVOUS` for no buffer, or a number
 * of elements. Conflation is not supported.
 */
public fun <T> FlowCollector<T>.buffered(capacity: Int = Channel.BUFFERED): FlowCollector<T> {
    require(capacity >= 0 || capacity == Channel.BUFFERED) {
        "Buffer size should be non-negative or BUFFERED, but was $capacity"
    }

    return BufferedCollector(this, capacity)
}
