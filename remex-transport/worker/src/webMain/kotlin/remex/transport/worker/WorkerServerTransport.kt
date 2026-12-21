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
