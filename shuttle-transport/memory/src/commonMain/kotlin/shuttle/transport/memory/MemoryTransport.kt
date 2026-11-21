package shuttle.transport.memory

import shuttle.transport.ClientTransport
import shuttle.transport.Connection
import shuttle.transport.ServerTransport

public interface MemoryTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Connection>

public fun MemoryTransport(): MemoryTransport = MemoryTransportImpl()