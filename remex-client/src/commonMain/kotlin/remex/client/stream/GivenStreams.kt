package remex.client.stream

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.internal.session.crossingCapacity

/**
 * What a written input gives the server by its place, since none is a leaf: its flows, its
 * collectors and its callbacks, each in the order of the input. One that the input does not give,
 * like a nullable collector that is null, is `null` at its place.
 */
internal class GivenStreams {

    val flows = mutableListOf<GivenFlow<*>?>()
    val collectors = mutableListOf<GivenCollector<*>?>()
    val callbacks = mutableListOf<GivenCallback<*>?>()

    val isEmpty: Boolean
        get() = flows.isEmpty() && collectors.isEmpty() && callbacks.isEmpty()
}

/**
 * A flow that the server collects, each of its elements written with [element].
 */
internal class GivenFlow<T>(
    val flow: Flow<T>,
    val element: (value: T, elements: LeafWriter) -> Unit
)

/**
 * A collector that the server emits into, each of its elements read with [element].
 */
internal class GivenCollector<T>(
    val collector: FlowCollector<T>,
    val element: (elements: LeafReader) -> T
) {

    /**
     * How many elements the server emits ahead of the collector. The flow returned to the caller
     * is buffered like a flow crossing, and a collector that the caller buffered by what it asked
     * for. Any other collector of the caller takes each element before the emit of the program
     * returns.
     */
    fun capacity(window: Int): Int = when (collector) {
        is DownstreamCollector -> crossingCapacity(null, window)
        is BufferedCollector -> crossingCapacity(collector.capacity, window)
        else -> 0
    }
}

/**
 * A callback that the server calls back. Each [call] reads its values, calls the [function] with
 * them and writes what it returns.
 */
internal class GivenCallback<F : Function<*>>(
    val function: F,
    val call: suspend (function: F, values: LeafReader, result: LeafWriter) -> Unit
)
