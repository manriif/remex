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

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import remex.transport.RemexTransportApi
import remex.transport.ServerConnection
import remex.utils.closeable.UnsafeCloseableScope

internal class WorkerServerTransportImpl(private val scope: Endpoint) :
    WorkerServerTransport,
    UnsafeCloseableScope() {

    private val accepted = Channel<ServerConnection<Unit>>(Channel.UNLIMITED) { it.close() }
    private val open = mutableListOf<PortConnection>()

    @RemexTransportApi
    override val connections: Flow<ServerConnection<Unit>> = accepted.receiveAsFlow()

    private val listener = messageListener { event ->
        val port = firstPort(event)

        if (isMarker(event.data, CONNECT) && port != null) {
            accept(port)
        }
    }

    init {
        scope.addEventListener("message", listener)
        scope.postMessage(READY.toJsString(), JsArray())
    }

    private fun accept(port: MessagePort) {
        val connection = PortConnection(port) { open -= it }

        open += connection
        val _ = accepted.trySend(connection)
    }

    override fun onClose() {
        scope.removeEventListener("message", listener)
        scope.postMessage(CLOSED.toJsString(), JsArray())
        accepted.close()
        open.toList().forEach { it.close() }
    }
}
