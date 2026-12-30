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
package remex.transport.worker

import kotlinx.coroutines.CompletableDeferred
import remex.transport.ClientConnection
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.utils.closeable.UnsafeCloseableScope

/**
 * The worker tells when its server listens, so no connection is posted before, and when it
 * closes, so a new connection fails instead of waiting forever.
 */
internal class WorkerClientTransportImpl(
    private val worker: Endpoint,
    private val end: () -> Unit
) : WorkerClientTransport,
    UnsafeCloseableScope() {

    private val ready = CompletableDeferred<Unit>()
    private val connections = mutableListOf<PortConnection>()
    private var refused = false

    private val listener = messageListener { event ->
        when {
            isMarker(event.data, READY) -> ready.complete(Unit)
            isMarker(event.data, CLOSED) -> refuse()
        }
    }

    // A worker that fails closes the transport.
    private val failure = errorListener(::close)

    init {
        worker.addEventListener("message", listener)
        worker.addEventListener("error", failure)
    }

    @RemexTransportApi
    override suspend fun connect(): ClientConnection {
        ready.await()

        if (refused) {
            throw ConnectionClosedException()
        }

        return notClosed({ "Transport is closed" }) {
            val channel = MessageChannel()
            val connection = PortConnection(channel.port1) { connections -= it }

            connections += connection
            worker.postMessage(marker(CONNECT), transferred(channel.port2))
            connection
        }
    }

    // The server ended the connections it accepted. One posted while it closed is never accepted,
    // so it ends here.
    private fun refuse() {
        refused = true
        connections.toList().forEach { it.close() }
    }

    override fun onClose() {
        worker.removeEventListener("message", listener)
        worker.removeEventListener("error", failure)
        ready.completeExceptionally(IllegalStateException("Transport is closed"))
        connections.toList().forEach { it.close() }
        end()
    }
}