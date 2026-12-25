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
package remex.transport

/**
 * A connection between a client and a server, which carries messages both ways, in order.
 *
 * Once the connection is closed, from either side, sending and receiving throw
 * [ConnectionClosedException].
 */
public interface Connection : AutoCloseable {

    /**
     * How many elements a flow that crosses the connection runs ahead of its collection, unless
     * the program buffers it otherwise.
     *
     * By default, it is 64, the capacity that kotlinx.coroutines gives `Channel.BUFFERED`. A
     * connection with more latency needs more to keep a flow going.
     */
    public val flowWindow: Int
        get() = 64

    /**
     * Sends a message, whose values [message] writes. It writes them in the calling coroutine,
     * before the call suspends. A [message] that fails sends nothing, and its failure is thrown.
     *
     * @throws ConnectionClosedException if the connection is closed
     */
    public suspend fun send(message: Sink.() -> Unit)

    /**
     * Suspends until a message arrives, and returns it. The message stays readable while the
     * connection receives the next ones, since its receiver may read it later.
     *
     * @throws ConnectionClosedException if the connection is closed
     */
    public suspend fun receive(): Source
}
