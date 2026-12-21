package remex.transport.memory

import remex.transport.ClientTransport
import remex.transport.ServerTransport

/**
 * A transport that connects a client and a server of the same process, in memory. One object is
 * both sides: the server and the client take the same transport.
 *
 * ```kotlin
 * val transport = MemoryTransport()
 *
 * val server = RemexServer.local(AppServerEnvironment(), transport)
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * Messages keep their values as they are, without encoding them. So a `ByteArray` reaches the
 * other side as the same array, which both sides then share. Closing the transport closes its
 * connections and refuses new ones.
 */
public interface MemoryTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Unit>

/**
 * Creates a transport that connects a client and a server of the same process.
 */
public fun MemoryTransport(): MemoryTransport = MemoryTransportImpl()