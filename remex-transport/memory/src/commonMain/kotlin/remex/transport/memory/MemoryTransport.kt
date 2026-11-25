package remex.transport.memory

import remex.transport.ClientTransport
import remex.transport.Connection
import remex.transport.ServerTransport

public interface MemoryTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Connection>

public fun MemoryTransport(): MemoryTransport = MemoryTransportImpl()