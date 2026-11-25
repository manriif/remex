package remex.tests

import remex.transport.ClientTransport
import remex.transport.Connection
import remex.transport.ServerTransport
import remex.transport.memory.MemoryTransport

// The two sides of the transport the tests run over.
interface TestTransport :
    AutoCloseable,
    ClientTransport,
    ServerTransport<Connection> {

    // The window of its connections.
    val flowWindow: Int
}

// The memory transport, or Ktor's test engine when the JVM tests run through jvmKtorTest.
expect fun TestTransport(): TestTransport

class MemoryTestTransport(transport: MemoryTransport = MemoryTransport()) :
    TestTransport,
    AutoCloseable by transport,
    ClientTransport by transport,
    ServerTransport<Connection> by transport {

    override val flowWindow: Int = 64
}
