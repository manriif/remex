package shuttle.tests.handshake

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.server.ServerEnvironmentFactory
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.transport.Connection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A refused client learns why its service does not match the server.
class HandshakeTest {

    @Test
    fun retypedFunction() = refused(
        environment = RetypedServerEnvironment { RetypedServerService() },
        reason = "Function echo of service test.HandshakeService is not offered, or has " +
                "another signature on the server"
    )

    @Test
    fun removedFault() = refused(
        environment = TruncatedServerEnvironment { TruncatedServerService() },
        reason = "Fault other at 1 of service test.HandshakeService is not offered"
    )

    @Test
    fun reorderedFaults() = refused(
        environment = ReorderedServerEnvironment { ReorderedServerService() },
        reason = "Fault group at 0 of service test.HandshakeService is another fault or has " +
                "other fields on the server"
    )

    @Test
    fun changedFault() = refused(
        environment = ChangedServerEnvironment { ChangedServerService() },
        reason = "Fault group at 0 of service test.HandshakeService is another fault or has " +
                "other fields on the server"
    )

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun refused(environment: ServerEnvironmentFactory<Connection>, reason: String) = runTest {
        val transport = TestTransport()
        val server = ShuttleServer.local(environment, transport)
        val client = ShuttleClient(HandshakeClientEnvironment(), transport)

        try {
            val failure = assertFailsWith<IllegalStateException> { client.echo(1) }
            assertEquals("The server refused the connection: $reason", failure.message)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
