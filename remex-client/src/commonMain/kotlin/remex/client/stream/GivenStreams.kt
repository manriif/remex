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
