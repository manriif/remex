/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.tests.database

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.stdlib.dsl.First
import remex.client.stdlib.dsl.GetValue
import remex.client.stdlib.dsl.IllegalStateException
import remex.client.stdlib.dsl.JoinToString
import remex.client.stdlib.dsl.Reversed
import remex.client.stdlib.dsl.SumOf
import remex.handle.ResourceHandle
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.database.dsl.ConnectAll
import remex.tests.database.dsl.Count
import remex.tests.database.dsl.Disks
import remex.tests.database.dsl.Find
import remex.tests.database.dsl.Label
import remex.tests.database.dsl.Largest
import remex.tests.database.dsl.Listed
import remex.tests.database.dsl.Lookup
import remex.tests.database.dsl.Name
import remex.tests.database.dsl.Names
import remex.tests.database.dsl.Open
import remex.tests.database.dsl.Paired
import remex.tests.database.dsl.Registry
import remex.tests.database.dsl.Select
import remex.tests.database.dsl.Size
import remex.tests.database.dsl.Sizes
import remex.tests.database.dsl.Tagged
import remex.tests.database.dsl.Volumes
import remex.tests.database.dsl.get
import remex.tests.database.dsl.set
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
        val transport = TestTransport()
        val service = DatabaseServerService()
        val server = RemexServer.local(DatabaseServerEnvironment { service }, transport)
        val client = RemexClient(DatabaseClientEnvironment(), transport)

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
                ConnectAll(input.Count, collector)
            }

            For(sessions) { _, session ->
                input.Opened.Emit(Opened(session.Connection))
            }

            Named(Literal("collected"))
        }

        val handles = mutableListOf<ResourceHandle<Connection>>()
        val _ = collect(Collect(2) { handles += it.connection })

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

            For(input.Uses) { _, use ->
                names += use.Connection.Name()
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
                    first = handles.Connections.First().Name(),
                    connections = handles.Connections.Reversed()
                )
            )
        }

        val result = handled(Handles(listOf(first, second)))

        assertEquals("a", result.first)
        assertEquals("b", client.name(result.connections.first()))
    }

    // Handles stay on the server. Programs read them from a namespace, pass them to functions and
    // hold them in collections. Remex never closes their objects.
    @Test
    fun serverHandles() = database { client, server ->
        val sized by client.programs.creating(Name, Named) { input ->
            val registry by Catalog.Registry
            val volume = registry.Find(input.Value)
            val volumes by registry.Volumes()
            val total by volumes.All.SumOf { it.Size() }

            Named(
                volume.Size().ToString() + "/" + total + "/" +
                        volumes.Largest.OrThrow().Size() + "/" + volume.ToString()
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
            val volume = registry.Lookup(input.Value)

            If(volume.IsNull()) {
                Return(Named(Literal("none")))
            }

            val sizes by Sizes(registry, MutableListOf(Literal("a"), input.Value))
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
            val maybe = input.Connection

            If(maybe.IsNull()) {
                Return(Named(Literal("none")))
            }

            Named(maybe.OrThrow().Name())
        }

        val opened by client.programs.creating(Name, MaybeOpened) { input ->
            If(input.Value Equals Literal("")) {
                Return(MaybeOpened(Null))
            }

            MaybeOpened(Open(input.Value))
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
            Return(Named(Open(input.Value).Name()))
        }

        assertEquals("local", name(Name("local")).name)
        server.opened.single().closed.await()
    }

    // The resources an invocation did not export close the last created first, like nested use,
    // so a statement closes before the connection it runs on.
    @Test
    fun unexportedCloseOrder() = database { client, server ->
        val names by client.programs.creating(Name, Named) { input ->
            val first by Open(input.Value)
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
            val first by Open(input.Value).Use { it.Name() }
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
                Open(input.Value).Use { Throw(IllegalStateException(Literal("boom"))) }
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = error.Data.Message.OrThrow()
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
            Return(Named(input.Connection.Name()))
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
                collector.Emit(input.Connection.Name())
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
            val connection by Open(input.Value)

            Produce(String.adapter) { collector ->
                collector.Emit(connection.Name())
            }
        }

        assertFailsWith<IllegalStateException> {
            names(Name("local"))
        }
    }

    // The client closes a resource through its handle, and waits until the server closed it.
    @Test
    fun clientClose() = database { client, server ->
        val connection = client.exported("released")
        connection.close()

        assertTrue(server.opened.single().closed.isCompleted)

        // Closing it again does nothing, like a Kotlin resource.
        connection.close()
    }

    // A program closes a resource, which no later invocation can use.
    @Test
    fun programClose() = database { client, server ->
        val connection = client.exported("closed")

        val close by client.programs.creating(Use, Named) { input ->
            input.Connection.Close()
            Return(Named(Literal("done")))
        }

        val name by client.programs.creating(Use, Named) { input ->
            Return(Named(input.Connection.Name()))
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

    // The function of a direct call reads its arguments from the message. One that cannot be
    // read, like a resource closed since, fails that call alone.
    @Test
    fun closedArgument() = database { client, _ ->
        val closed = client.exported("closed")
        val kept = client.open("kept")

        val close by client.programs.creating(Use, Named) { input ->
            input.Connection.Close()
            Return(Named(Literal("done")))
        }

        val _ = close(Use(closed))

        val failure = assertFailsWith<IllegalStateException> {
            client.name(closed)
        }

        assertTrue("closed" in failure.message.orEmpty(), failure.message)
        assertEquals("kept", client.name(kept))
    }

    // A generic function of a resource or of a handle, like a query that maps each row.
    @Test
    fun genericFunctions() = database { client, _ ->
        val connection = client.open("db")

        assertEquals("db" to 4, client.tagged(Int.adapter, connection, 4))

        val described by client.programs.creating(Name, Named) { input ->
            val opened by Open(input.Value)
            val rows by opened.Select(String.adapter, Literal(2)) { it.ToString() }
            val tagged by opened.Tagged(Int.adapter, Literal(5))
            val registry by Catalog.Registry
            val paired by registry.Find(Literal("b")).Paired(String.adapter, Literal("x"))

            val text = rows.JoinToString() + "/" + tagged.First + tagged.Second.ToString()
            Named(text + "/" + paired.First.ToString() + paired.Second)
        }

        assertEquals("2, 3/db5/3x", described(Name("db")).name)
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
        val other = RemexClient(DatabaseClientEnvironment(), transport)

        try {
            val name by other.programs.creating(Use, Named) { input ->
                Return(Named(input.Connection.Name()))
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

    private lateinit var transport: TestTransport

    // Opens a connection in a program, which exports it.
    private suspend fun RemexClient<DatabaseClientEnvironment>.exported(
        name: String
    ): ResourceHandle<Connection> {
        val open by programs.creating(Name, Opened) { input ->
            Return(Opened(Open(input.Value)))
        }

        return open(Name(name)).connection
    }

    private fun database(
        block: suspend (
            client: RemexClient<DatabaseClientEnvironment>,
            server: DatabaseServerService
        ) -> Unit
    ) = runTest {
        transport = TestTransport()
        val service = DatabaseServerService()
        val server = RemexServer.local(DatabaseServerEnvironment { service }, transport)
        val client = RemexClient(DatabaseClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
