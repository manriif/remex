package remex.tests.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.ServerObserver
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.session.dsl.Count
import remex.tests.session.dsl.Hold
import remex.tests.session.dsl.Lease
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.Connection
import remex.transport.ConnectionClosedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class SessionTest {

    // A lost connection fails the invocations it carried, and the server ends their programs and
    // closes what they held. The next invocation opens a new session.
    @Test
    fun lostConnection() = session { client, service, connections ->
        val held by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Hold(Lease()) + value)
        }

        val call = async { runCatching { held(1) } }

        service.held.await()
        connections.drop()

        assertIs<ConnectionClosedException>(call.await().exceptionOrNull())
        service.leases.single().closed.await()
        assertEquals(2, client.echo(2))
    }

    // A client stopping a stream early ends its producer on the server, which closes what the
    // producer held.
    @Test
    fun stoppedStream() = session { client, service, _ ->
        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { start ->
            Produce(Int.adapter) { collector ->
                Count(Lease(), start, collector)
            }
        }

        assertEquals(5, counted(5).first())
        service.leases.single().closed.await()
    }

    // A client breaking the protocol ends its session, and the server owner learns why.
    @Test
    fun brokenProtocol() = runTest {
        val failure = CompletableDeferred<Throwable>()
        val transport = TestTransport()

        val observer = object : ServerObserver<Connection> {

            override fun closed(connection: Connection, cause: Throwable?) {
                if (cause != null) {
                    val _ = failure.complete(cause)
                }
            }
        }

        val server = RemexServer.local(
            factory = SessionServerEnvironment { SessionServerService() },
            transport = transport,
            observer = observer
        )

        val connection = transport.connect()

        try {
            // The handshake starts with the protocol version, which an empty message lacks.
            connection.send {}
            assertNotNull(failure.await().message)
        } finally {
            connection.close()
            server.close()
            transport.close()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun session(
        block: suspend TestScope.(
            client: RemexClient<SessionClientEnvironment>,
            service: SessionServerService,
            connections: DroppingTransport
        ) -> Unit
    ) = runTest {
        val service = SessionServerService()
        val transport = TestTransport()
        val connections = DroppingTransport(transport)
        val server = RemexServer.local(SessionServerEnvironment { service }, transport)
        val client = RemexClient(SessionClientEnvironment(), connections)

        try {
            block(client, service, connections)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    // Connects through another transport, and drops the connections it made on demand.
    private class DroppingTransport(private val transport: ClientTransport) : ClientTransport {

        private val connections = mutableListOf<ClientConnection>()

        override suspend fun connect(): ClientConnection =
            transport.connect().also(connections::add)

        fun drop() = connections.forEach(ClientConnection::close)
    }
}
