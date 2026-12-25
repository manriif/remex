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

import remex.transport.ServerTransport

/**
 * The transport of a worker that serves the page that started it.
 *
 * Each connection of the page comes as the port of its message channel. Other messages are left to
 * the worker.
 */
public interface WorkerServerTransport :
    AutoCloseable,
    ServerTransport<Unit>

/**
 * Creates the transport of the worker that runs the code. It listens, then tells the page that it
 * is ready. Closing it tells the page too.
 *
 * ```kotlin
 * // The main of the worker script
 * fun main() {
 *     val server = RemexServer.local(AppServerEnvironment(), WorkerServerTransport())
 * }
 * ```
 */
public fun WorkerServerTransport(): WorkerServerTransport = WorkerServerTransportImpl(self)
