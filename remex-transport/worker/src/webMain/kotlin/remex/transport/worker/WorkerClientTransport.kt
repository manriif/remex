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

import koworker.WorkerScript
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
 * @param name the name of the worker, which the tools of the browser show in place of the address
 * of its script, like `sqlite-1` for one worker of a pool
 */
public fun WorkerClientTransport(
    url: String,
    module: Boolean = false,
    name: String? = null
): WorkerClientTransport {
    val worker = createWorker(url, module, name)

    return WorkerClientTransportImpl(worker, end = worker::terminate)
}

/**
 * Starts the worker of a [script] that Koworker builds, and returns the transport to its server.
 * A worker that fails closes the transport.
 *
 * ```kotlin
 * val transport = WorkerClientTransport(WorkerScripts.Sqlite)
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * @param name the name of the worker, the one of its script unless several workers run that
 * script, like `sqlite-1` and `sqlite-2`
 */
public fun WorkerClientTransport(
    script: WorkerScript,
    name: String = script.name
): WorkerClientTransport {
    val worker = koworker.Worker(script, name)
    val endpoint = worker.jsWorker.unsafeCast<Endpoint>()

    return WorkerClientTransportImpl(endpoint, end = worker::terminate)
}
