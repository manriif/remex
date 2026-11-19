package shuttle.tests.database

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.adapter.adapter
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.stdlib.dsl.IllegalStateException
import shuttle.resource.ResourceHandle
import shuttle.server.ShuttleServer
import shuttle.tests.database.dsl.ConnectAll
import shuttle.tests.database.dsl.Count
import shuttle.tests.database.dsl.Disks
import shuttle.tests.database.dsl.Find
import shuttle.tests.database.dsl.Label
import shuttle.tests.database.dsl.Largest
import shuttle.tests.database.dsl.Listed
import shuttle.tests.database.dsl.Lookup
import shuttle.tests.database.dsl.Name
import shuttle.tests.database.dsl.Names
import shuttle.tests.database.dsl.Open
import shuttle.tests.database.dsl.Query
import shuttle.tests.database.dsl.Registry
import shuttle.tests.database.dsl.Size
import shuttle.tests.database.dsl.Sizes
import shuttle.tests.database.dsl.Volumes
import shuttle.tests.database.dsl.get
import shuttle.tests.database.dsl.set
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import shuttle.client.stdlib.dsl.Count
import shuttle.client.stdlib.dsl.Find
import shuttle.client.stdlib.dsl.First
import shuttle.client.stdlib.dsl.GetValue
import shuttle.client.stdlib.dsl.JoinToString
import shuttle.client.stdlib.dsl.SumOf
import shuttle.client.stdlib.dsl.Reversed
import shuttle.client.stdlib.dsl.ToList

class ResourceTest {

    // A handle crosses inside models: in an output, and below the top of an input.
    @Test
    fun nestedHandles() = database { client, server ->
        val session = client.connect("main")

        assertEquals("main", session.name)
        assertEquals("main", client.name(session.connection))
        assertEquals(3 * 2 + 4, client.run(Query(session.connection, "abc"), 2))
        assertFalse(server.opened.single().closed.isCompleted)
    }

    // Closing the server ends its sessions, each closing the resources its client held. Its join
    // returns once they all ended.
    @Test
    fun serverJoin() = runTest {
        val transport = MemoryTransport()
        val service = DatabaseServerService()
        val server = ShuttleServer(DatabaseServerEnvironment(service), transport)
        val client = ShuttleClient(DatabaseClientEnvironment(), transport)

        val _ = client.connect("main")

        server.close()
        server.join()

        assertTrue(service.opened.single().closed.isCompleted)

        client.close()
        transport.close()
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

        assertEquals("db0db1", joined(Name("")).name)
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
        val _ = collect(Collect(2, FlowCollector { handles += it.connection }))

        assertEquals(listOf("db0", "db1"), handles.map { client.name(it) })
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

        assertEquals("firstsecond", named(Uses(flowOf(Use(first), Use(second)))).name)
    }

    // A nullable handle is null or a handle, as a field, below a nullable model and in outputs.
    @Test
    fun nullableHandles() = database { client, _ ->
        val connection = client.exported("main")

        assertEquals("main", client.nameOr(connection, "none"))
        assertEquals("none", client.nameOr(null, "none"))
        assertEquals(3 + 4, client.measure(Query(connection, "abc"), 0))
        assertEquals(9, client.measure(null, 9))
        assertEquals(null, client.find("").connection)

        val found = client.find("other").connection
        assertEquals("other", client.name(found!!))
    }

    // Handles travel in collections and maps, both ways.
    @Test
    fun handleCollections() = database { client, _ ->
        val first = client.exported("a")
        val second = client.exported("b")

        val pooled = client.poolAll(
            connections = listOf(first, second),
            spare = mapOf("spare" to first, "none" to null)
        )

        assertEquals(listOf("a", "b", "a", "-"), pooled.names)
        assertEquals("b", client.name(pooled.connections.first()))

        val handled by client.programs.creating(Handles, Handled) { handles ->
            Return(
                Handled(
                    first = handles.connections.First().Name(),
                    connections = handles.connections.Reversed()
                )
            )
        }

        val result = handled(Handles(listOf(first, second)))

        assertEquals("a", result.first)
        assertEquals("b", client.name(result.connections.first()))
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

        assertEquals("3/4/3/Handle", sized(Name("b")).name)
        assertFalse(server.disks.disks.any { it.closed })
    }

    // A handle takes index operators, so a program swaps the volumes of a registry like the
    // elements of a list.
    @Test
    fun indexOperators() = database { client, _ ->
        val swapped by client.programs.creating(Name, Named) { _ ->
            val registry by Catalog.Registry
            val first by registry[Literal(0)]

            registry[Literal(0)] = registry[Literal(1)]
            registry[Literal(1)] = first

            Named(registry[Literal(0)].Label + "," + registry[Literal(1)].Label)
        }

        assertEquals("disk b,disk a", swapped(Name("")).name)
    }

    // Markers in collections, pairs and flows reach the server as the types bound to them.
    @Test
    fun boundContainers() = database { client, _ ->
        val nested by client.programs.creating(Name, Named) { _ ->
            val registry by Catalog.Registry
            val disks by registry.Disks()
            val largest by Largest(disks)
            val listed by registry.Listed().ToList()

            Named(
                disks.Size.ToString() + "/" + largest.First.Label + "=" + largest.Second + "/" +
                        listed.JoinToString(Literal(",")) { it.Label }
            )
        }

        assertEquals("2/disk b=3/disk a,disk b", nested(Name("")).name)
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

        assertEquals("3/1/2/disk b", found(Name("b")).name)
        assertEquals("none", found(Name("c")).name)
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

        assertEquals("main", named(MaybeUse(connection)).name)
        assertEquals("none", named(MaybeUse(null)).name)
        assertEquals(null, opened(Name("")).connection)
        assertEquals("kept", client.name(opened(Name("kept")).connection!!))
    }

    // A resource the invocation did not export is closed when it ends.
    @Test
    fun unexportedIsClosed() = database { client, server ->
        val name by client.programs.creating(Name, Named) { input ->
            Return(Named(Open(input.value).Name()))
        }

        assertEquals("local", name(Name("local")).name)
        server.opened.single().closed.await()
    }

    // The resources an invocation did not export close the last created first, like nested use,
    // so a statement closes before the connection it runs on.
    @Test
    fun unexportedCloseOrder() = database { client, server ->
        val names by client.programs.creating(Name, Named) { input ->
            val first by Open(input.value)
            val second by Open(Literal("second"))

            Named(first.Name() + second.Name())
        }

        assertEquals("firstsecond", names(Name("first")).name)
        server.opened.forEach { it.closed.await() }
        assertEquals(listOf("second", "first"), server.closedOrder)
    }

    // Use closes its resource when its body ends, before the resources opened after it.
    @Test
    fun use() = database { client, server ->
        val names by client.programs.creating(Name, Named) { input ->
            val first by Open(input.value).Use { connection -> connection.Name() }
            val second by Open(Literal("second"))

            Named(first + second.Name())
        }

        assertEquals("usedsecond", names(Name("used")).name)
        server.opened.forEach { it.closed.await() }
        assertEquals(listOf("used", "second"), server.closedOrder)
    }

    // Use closes its resource when its body fails too.
    @Test
    fun useFailure() = database { client, server ->
        val names by client.programs.creating(Name, Named) { input ->
            var label by "none"

            Try<Unit> {
                Open(input.value).Use { Throw(IllegalStateException(Literal("boom"))) }
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = error.data.message.OrThrow()
            }

            Named(label + Open(Literal("second")).Name())
        }

        assertEquals("boomsecond", names(Name("failed")).name)
        server.opened.forEach { it.closed.await() }
        assertEquals(listOf("failed", "second"), server.closedOrder)
    }

    // An exported resource outlives its invocation and serves the next ones.
    @Test
    fun exportedIsKept() = database { client, server ->
        val connection = client.exported("kept")

        val query by client.programs.creating(Use, Named) { input ->
            Return(Named(input.connection.Name()))
        }

        assertEquals("kept", query(Use(connection)).name)
        assertFalse(server.opened.single().closed.isCompleted)
    }

    // A returned flow reads a resource the client holds, at each collection.
    @Test
    fun flowReadsHeld() = database { client, _ ->
        val connection = client.exported("held")

        val names by client.programs.creating(Use, String.adapter.flow) { input ->
            Produce(String.adapter) { collector ->
                collector.Emit(input.connection.Name())
            }
        }

        val flow = names(Use(connection))

        assertEquals(listOf("held"), flow.toList())
        assertEquals(listOf("held"), flow.toList())
    }

    // The client could never release a resource only a returned flow holds, so it is refused.
    @Test
    fun flowReadsUnheld() = database { client, _ ->
        val names by client.programs.creating(Name, String.adapter.flow) { input ->
            val connection by Open(input.value)

            Produce(String.adapter) { collector ->
                collector.Emit(connection.Name())
            }
        }

        assertFailsWith<IllegalStateException> {
            names(Name("local"))
        }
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

        val _ = close(Use(connection))
        server.opened.single().closed.await()

        val failure = assertFailsWith<IllegalStateException> {
            name(Use(connection))
        }

        assertTrue("closed" in failure.message.orEmpty(), failure.message)
    }

    // A direct call returns a handle, other direct calls take it.
    @Test
    fun directCalls() = database { client, _ ->
        val connection = client.open("direct")

        assertEquals("direct", client.name(connection))
        assertEquals(3, client.query(connection, "abc"))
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
                name(Use(connection))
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

        return open(Name(name)).connection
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
