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

import remex.transport.ClientConnection
import remex.transport.ConnectionClosedException
import remex.transport.ServerConnection
import remex.transport.Sink
import remex.transport.Source
import remex.utils.concurrent.SingleConsumerQueue

/**
 * A connection over a message port. Each message is one text of its values, see [TextSink]. The
 * messages sent in one turn of the event loop leave together, as one array, since each post costs
 * the other side a task. A null message is the end of the connection. Closing either side ends
 * both, after the messages sent before. A page or a worker runs on one thread, so its state needs
 * no lock.
 */
internal class PortConnection(
    private val port: MessagePort,
    private val onEnd: (PortConnection) -> Unit
) : ClientConnection,
    ServerConnection<Unit> {

    override val metadata: Unit
        get() = Unit

    private val incoming = SingleConsumerQueue<JsAny>()
    private var ended = false

    // The messages of the current turn, posted once it ends.
    private var batch: JsArray<JsAny?>? = null
    private val post: () -> Unit = ::post

    // What the last message took, which the next one has room for at first.
    private var room = MIN_ROOM

    init {
        port.onmessage = { event ->
            val data = event.data

            if (data != null && isArray(data)) {
                @Suppress("RemoveExplicitTypeArguments")
                received(data.unsafeCast<JsArray<JsAny?>>())
            } else {
                end()
            }
        }
    }

    private fun received(messages: JsArray<JsAny?>) {
        for (index in 0 until messages.length) {
            messages[index]?.let(incoming::add)
        }
    }

    override suspend fun send(message: Sink.() -> Unit) {
        if (ended) {
            throw ConnectionClosedException()
        }

        val sink = TextSink(room)

        sink.use(message)
        room = sink.size.coerceIn(MIN_ROOM, MAX_ROOM)

        val batch = batch ?: JsArray<JsAny?>().also {
            batch = it
            queueMicrotask(post)
        }

        batch[batch.length] = sink.toMessage()
    }

    private fun post() {
        val messages = batch ?: return

        batch = null
        port.postMessage(messages)
    }

    override suspend fun receive(): Source =
        TextSource(incoming.take() ?: throw ConnectionClosedException())

    // Tells the other side, after what was sent before, then ends this one.
    override fun close() {
        if (!ended) {
            post()
            port.postMessage(null)
            end()
        }
    }

    private fun end() {
        if (!ended) {
            ended = true
            batch = null
            port.close()
            incoming.close()
            onEnd(this)
        }
    }

    private companion object {

        const val MIN_ROOM = 32
        const val MAX_ROOM = 4096
    }
}
