package shuttle.tests

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.transport.ClientConnection
import shuttle.transport.ClientTransport
import shuttle.transport.Sink
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallTest {

    // A program crosses once per server. The first session sends its binary after its hash, which
    // the server missed, a later session only its hash.
    @Test
    fun byHash() = runTest {
        val transport = TestTransport()
        val server = ShuttleServer.local(RoundTripServerEnvironment(), transport)
        val first = CountingTransport(transport)
        val second = CountingTransport(transport)

        try {
            assertEquals(6, doubled(first))
            assertEquals(6, doubled(second))
            assertEquals(first.sent - 1, second.sent)
        } finally {
            server.close()
            transport.close()
        }
    }
}

// Counts the messages its connections send.
private class CountingTransport(private val transport: ClientTransport) : ClientTransport {

    var sent = 0

    override suspend fun connect(): ClientConnection {
        val connection = transport.connect()

        return object : ClientConnection by connection {

            override suspend fun send(message: Sink.() -> Unit) {
                sent++
                connection.send(message)
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Program
///////////////////////////////////////////////////////////////////////////

// Doubles a value with a program of a client over the transport.
internal suspend fun doubled(transport: ClientTransport): Int {
    val client = ShuttleClient(RoundTripClientEnvironment(), transport)

    val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
        Return(value * Literal(2))
    }

    return try {
        doubled(3)
    } finally {
        client.close()
    }
}
