package remex.transport.worker

import remex.transport.Connection
import remex.transport.ServerTransport

// The transport of a worker serving the page that started it. Each connection of the page comes
// as the port of its message channel. Other messages are left to the worker.
public interface WorkerServerTransport :
    AutoCloseable,
    ServerTransport<Connection>

// Listens in the worker running the code, then tells the page. Closing it tells the page too.
public fun WorkerServerTransport(): WorkerServerTransport = WorkerServerTransportImpl(self)
