package shuttle.database

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.database.dsl.Name
import shuttle.database.dsl.Open
import shuttle.database.dsl.Query
import shuttle.resource.ResourceHandle
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResourceTest {

    // A resource the invocation did not export is closed when it ends.
    @Test
    fun unexportedIsClosed() = database { client, server ->
        val name by client.programs.creating(Name, Named) { input ->
            Return(Named(input.value.Open().Name()))
        }

        assertEquals("local", name(Name("local")).await().name)
        server.opened.single().closed.await()
    }

    // An exported resource outlives its invocation and serves the next ones.
    @Test
    fun exportedIsKept() = database { client, server ->
        val connection = client.exported("kept")

        val query by client.programs.creating(Use, Named) { input ->
            Return(Named(input.connection.Name()))
        }

        assertEquals("kept", query(Use(connection)).await().name)
        assertFalse(server.opened.single().closed.isCompleted)
    }

    // The client closes a resource through its handle.
    @Test
    fun clientClose() = database { client, server ->
        val connection = client.exported("released")
        connection.close()

        server.opened.single().closed.await()
    }

    // A program closes a resource, which no later invocation can use.
    @Test
    fun programClose() = database { client, server ->
        val connection = client.exported("closed")

        val close by client.programs.creating(Use, Named) { input ->
            input.connection.Close()
            Return(Named(Literal("done")))
        }

        val name by client.programs.creating(Use, Named) { input ->
            Return(Named(input.connection.Name()))
        }

        val _ = close(Use(connection)).await()
        server.opened.single().closed.await()

        val failure = assertFailsWith<IllegalStateException> {
            name(Use(connection)).await()
        }

        assertTrue("closed" in failure.message.orEmpty(), failure.message)
    }

    // A direct call returns a handle, other direct calls take it.
    @Test
    fun directCalls() = database { client, _ ->
        val connection = client.open("direct").await()

        assertEquals("direct", client.name(connection).await())
        assertEquals(3, client.query(Query(connection, "abc")).await())
    }

    // The resources a client holds are closed when its connection ends.
    @Test
    fun connectionEnd() = database { client, server ->
        val _ = client.exported("ended")
        client.close()

        server.opened.single().closed.await()
    }

    // A handle only works on the connection that received it.
    @Test
    fun foreignConnection() = database { client, server ->
        val connection = client.exported("foreign")
        val other = ShuttleClient(DatabaseClientEnvironment, transport)

        try {
            val name by other.programs.creating(Use, Named) { input ->
                Return(Named(input.connection.Name()))
            }

            val failure = assertFailsWith<IllegalStateException> {
                name(Use(connection)).await()
            }

            assertTrue("another connection" in failure.message.orEmpty(), failure.message)
            assertFalse(server.opened.single().closed.isCompleted)
        } finally {
            other.close()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private lateinit var transport: MemoryTransport

    // Opens a connection in a program, which exports it.
    private suspend fun ShuttleClient<DatabaseClientEnvironment>.exported(
        name: String
    ): ResourceHandle<Connection> {
        val open by programs.creating(Name, Opened) { input ->
            Return(Opened(input.value.Open()))
        }

        return open(Name(name)).await().connection
    }

    private fun database(
        block: suspend (
            client: ShuttleClient<DatabaseClientEnvironment>,
            server: DatabaseServerService
        ) -> Unit
    ) = runTest {
        transport = MemoryTransport()
        val service = DatabaseServerService()
        val server = ShuttleServer(DatabaseServerEnvironment(service), transport)
        val client = ShuttleClient(DatabaseClientEnvironment, transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
