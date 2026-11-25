package remex.transport.memory

import kotlinx.coroutines.test.runTest
import remex.transport.ClientTransport
import remex.transport.conformance.TransportConformance

class MemoryTransportTest : TransportConformance<MemoryTransport>() {

    override fun transports(block: suspend (ClientTransport, MemoryTransport) -> Unit) = runTest {
        val transport = MemoryTransport()

        try {
            block(transport, transport)
        } finally {
            transport.close()
        }
    }
}
