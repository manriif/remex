package shuttle.transport.worker

import shuttle.transport.ClientTransport

// The transport of a page to the Shuttle server its worker runs. Each connection gets a message
// channel of its own, whose port the worker receives. Once that server closes, connecting fails.
// Closing the transport ends the worker.
public interface WorkerClientTransport :
    AutoCloseable,
    ClientTransport

// Starts the worker of the script at the url, a module script when module is true, like the
// output of Kotlin/Wasm or of Kotlin/JS built with ES modules. A worker that fails closes the
// transport.
public fun WorkerClientTransport(url: String, module: Boolean = false): WorkerClientTransport {
    val worker = createWorker(url, module)
    val transport = WorkerClientTransportImpl(worker, end = worker::terminate)

    worker.onerror = { transport.close() }
    return transport
}
