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
