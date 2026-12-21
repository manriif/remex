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
