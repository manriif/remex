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

import remex.transport.ClientTransport

/**
 * The transport of a page to the Remex server that its worker runs.
 *
 * Each connection gets a message channel of its own, whose port the worker receives. Once that
 * server closes, connecting fails. Closing the transport ends the worker.
 */
public interface WorkerClientTransport :
    AutoCloseable,
    ClientTransport

/**
 * Starts the worker of the script at [url], and returns the transport to its server. A worker
 * that fails closes the transport.
 *
 * ```kotlin
 * val transport = WorkerClientTransport("worker.js")
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * @param module whether the script is a module, like the output of Kotlin/Wasm or of Kotlin/JS
 * built with ES modules
 */
public fun WorkerClientTransport(url: String, module: Boolean = false): WorkerClientTransport {
    val worker = createWorker(url, module)
    val transport = WorkerClientTransportImpl(worker, end = worker::terminate)

    worker.onerror = { transport.close() }
    return transport
}
