package shuttle.database

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.database.dsl.ConnectAll
import shuttle.database.dsl.Name
import shuttle.database.dsl.Count
import shuttle.database.dsl.Find
import shuttle.database.dsl.Label
import shuttle.database.dsl.Lookup
import shuttle.database.dsl.Sizes
import shuttle.database.dsl.Names
import shuttle.database.dsl.Open
import shuttle.database.dsl.Volumes
import shuttle.database.dsl.Size
import shuttle.database.dsl.Registry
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

    // A handle crosses inside models: in an output, and below the top of an input.
    @Test
    fun nestedHandles() = database { client, server ->
        val session = client.connect("main").await()

        assertEquals("main", session.name)
        assertEquals("main", client.name(session.connection).await())
        assertEquals(3 * 2 + 4, client.run(Query(session.connection, "abc"), 2).await())
        assertFalse(server.opened.single().closed.isCompleted)
    }

    // A server function emits handles into a produced flow, another one reads their resources.
    // The invocation exports none of them, so it closes them when it ends.
    @Test
    fun producedHandles() = database { client, server ->
        val joined by client.programs.creating(Name, Named) { _ ->
            val sessions by Produce(Session) { collector ->
                ConnectAll(Literal(2), collector)
            }

            Named(Names(sessions))
        }

        assertEquals("db0db1", joined(Name("")).await().name)
        server.opened.forEach { it.closed.await() }
    }

    // A client collector receives handles of its session, which outlive the invocation.
    @Test
    fun collectedHandles() = database { client, server ->
        val collect by client.programs.creating(Collect, Named) { input ->
            val sessions by Produce(Session) { collector ->
                ConnectAll(input.count, collector)
            }

            For(sessions) { _, session ->
                input.opened.Emit(Opened(session.connection))
            }

            Named(Literal("collected"))
        }

        val handles = mutableListOf<ResourceHandle<Connection>>()
        val _ = collect(Collect(2, FlowCollector { handles += it.connection })).await()

        assertEquals(listOf("db0", "db1"), handles.map { client.name(it).await() })
        assertTrue(server.opened.none { it.closed.isCompleted })
    }

    // A client flow sends handles of its session to the program.
    @Test
    fun streamedHandles() = database { client, _ ->
        val first = client.exported("first")
        val second = client.exported("second")

        val named by client.programs.creating(Uses, Named) { input ->
            var names by ""

            For(input.uses) { _, use ->
                names += use.connection.Name()
            }

            Named(names)
        }

        assertEquals("firstsecond", named(Uses(flowOf(Use(first), Use(second)))).await().name)
    }

    // A nullable handle is null or a handle, as a field, below a nullable model and in outputs.
    @Test
    fun nullableHandles() = database { client, _ ->
        val connection = client.exported("main")

        assertEquals("main", client.nameOr(connection, "none").await())
        assertEquals("none", client.nameOr(null, "none").await())
        assertEquals(3 + 4, client.measure(Query(connection, "abc"), 0).await())
        assertEquals(9, client.measure(null, 9).await())
        assertEquals(null, client.find("").await().connection)

        val found = client.find("other").await().connection
        assertEquals("other", client.name(found!!).await())
    }

    // Handles travel in collections and maps, both ways.
    @Test
    fun handleCollections() = database { client, _ ->
        val first = client.exported("a")
        val second = client.exported("b")

        val pooled = client.poolAll(
            connections = listOf(first, second),
            spare = mapOf("spare" to first, "none" to null)
        ).await()

        assertEquals(listOf("a", "b", "a", "-"), pooled.names)
        assertEquals("b", client.name(pooled.connections.first()).await())

        val handled by client.programs.creating(Handles, Handled) { handles ->
            Return(
                Handled(
                    first = handles.connections.First().Name(),
                    connections = handles.connections.Reversed()
                )
            )
        }

        val result = handled(Handles(listOf(first, second))).await()

        assertEquals("a", result.first)
        assertEquals("b", client.name(result.connections.first()).await())
    }

    // Handles stay on the server. Programs read them from a namespace, pass them to functions and
    // hold them in collections. Shuttle never closes their objects.
    @Test
    fun serverHandles() = database { client, server ->
        val sized by client.programs.creating(Name, Named) { input ->
            val registry by Catalog.Registry
            val volume = registry.Find(input.value)
            val volumes by registry.Volumes()
            val total by volumes.all.SumOf { it.Size() }

            Named(
                volume.Size().ToString() + "/" + total + "/" +
                        volumes.largest.OrThrow().Size() + "/" + volume.ToString()
            )
        }

        assertEquals("3/4/3/Handle", sized(Name("b")).await().name)
        assertFalse(server.disks.disks.any { it.closed })
    }

    // Functions of the service body cross through synthesized models: a nullable handle output,
    // and a handle beside a list giving a map.
    @Test
    fun declaredFunctions() = database { client, _ ->
        val found by client.programs.creating(Name, Named) { input ->
            val registry by Catalog.Registry
            val volume = registry.Lookup(input.value)

            If(volume.IsNull()) {
                Return(Named(Literal("none")))
            }

            val sizes by Sizes(registry, MutableListOf(Literal("a"), input.value))
            val found by volume.OrThrow()

            Named(
                found.Size().ToString() + "/" + sizes.GetValue(Literal("a")) + "/" +
                        registry.Count() + "/" + found.Label
            )
        }

        assertEquals("3/1/2/disk b", found(Name("b")).await().name)
        assertEquals("none", found(Name("c")).await().name)
    }

    // A program reads a nullable handle and returns one.
    @Test
    fun nullableProgramHandles() = database { client, _ ->
        val connection = client.exported("main")

        val named by client.programs.creating(MaybeUse, Named) { input ->
            val maybe = input.connection

            If(maybe.IsNull()) {
                Return(Named(Literal("none")))
            }

            Named(maybe.OrThrow().Name())
        }

        val opened by client.programs.creating(Name, MaybeOpened) { input ->
            If(input.value Equals Literal("")) {
                Return(MaybeOpened(Null))
            }

            MaybeOpened(Open(input.value))
        }

        assertEquals("main", named(MaybeUse(connection)).await().name)
        assertEquals("none", named(MaybeUse(null)).await().name)
        assertEquals(null, opened(Name("")).await().connection)
        assertEquals("kept", client.name(opened(Name("kept")).await().connection!!).await())
    }

    // A resource the invocation did not export is closed when it ends.
    @Test
    fun unexportedIsClosed() = database { client, server ->
        val name by client.programs.creating(Name, Named) { input ->
            Return(Named(Open(input.value).Name()))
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
        assertEquals(3, client.query(connection, "abc").await())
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
        val other = ShuttleClient(DatabaseClientEnvironment(), transport)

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
            Return(Opened(Open(input.value)))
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
        val client = ShuttleClient(DatabaseClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
