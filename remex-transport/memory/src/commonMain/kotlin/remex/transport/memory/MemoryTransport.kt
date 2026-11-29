package remex.transport.memory

import remex.transport.ClientTransport
import remex.transport.ServerTransport

/**
 * A transport that connects a client and a server of the same process, in memory.
 *
 * Messages keep their values as they are, without encoding them. Closing the transport closes its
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