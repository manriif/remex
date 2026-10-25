package shuttle.transport.memory

import shuttle.transport.ClientTransport
import shuttle.transport.ServerTransport

public interface MemoryTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport

public fun MemoryTransport(): MemoryTransport = MemoryTransportImpl()