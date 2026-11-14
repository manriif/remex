package shuttle.generic

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.adapter.flow
import shuttle.client.stdlib.dsl.Count
import shuttle.client.stdlib.dsl.First
import shuttle.client.stdlib.dsl.GreaterThan
import shuttle.generic.dsl.Tags
import shuttle.generic.dsl.Unbox
import shuttle.generic.dsl.Users
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class GenericTest {

    // Each use of a generic model gives its type parameters their type.
    @Test
    fun directCalls() = generic { client ->
        val page = client.users()

        assertEquals(listOf("Ada", "Bob"), page.items.map { it.name })
        assertEquals("b", page.next)
        assertEquals(listOf("Cy"), client.users("b").items.map { it.name })
        assertEquals(listOf("a", "b"), client.tags().items)
        assertEquals(listOf(listOf(1, 2), listOf(3)), client.pages().items.map { it.items })
        assertEquals(5, client.boxed(5).value)
        assertEquals("x", client.unbox(Box("x")))

        val entry = client.entry()

        assertEquals("ada", entry.key)
        assertEquals(36, entry.value.age)
    }

    // Programs read and build generic models through their typed twins.
    @Test
    fun programs() = generic { client ->
        val adults by client.programs.creating(exportAdapter = Int.adapter) {
            val page by Users()
            Return(page.items.Count { user -> user.age GreaterThan Literal(17) })
        }

        assertEquals(1, adults(Unit))

        val unboxed by client.programs.creating(exportAdapter = String.adapter) {
            // Box(value) would call the constructor of Box, which takes any value.
            Return(Unbox(Box.Transfer(Literal("y"))))
        }

        assertEquals("y", unboxed(Unit))
    }

    // A program returns a generic model through the adapter its type arguments give.
    @Test
    fun programOutput() = generic { client ->
        val summary by client.programs.creating(exportAdapter = Summary.Adapter(String.adapter)) {
            val page by Tags()
            Return(Summary(page.items.First(), page.items.Size))
        }

        val result = summary(Unit)

        assertEquals("a", result.first)
        assertEquals(2, result.count)
    }

    // A program returns a flow of models through the flow of their adapter.
    @Test
    fun programFlowOutput() = generic { client ->
        val summaries by client.programs.creating(
            exportAdapter = Summary.Adapter(String.adapter).flow
        ) {
            Produce(Summary.Adapter(String.adapter)) { collector ->
                val page by Tags()

                For(page.items) { _, tag ->
                    collector.Emit(Summary(tag, page.items.Size))
                }
            }
        }

        assertEquals(listOf("a" to 2, "b" to 2), summaries(Unit).toList().map {
            it.first to it.count
        })
    }

    // Generic models below a nullable, a nullable type argument and a list.
    @Test
    fun placements() = generic { client ->
        assertEquals(null, client.maybe(empty = true))
        assertEquals(listOf(1), client.maybe(empty = false)?.items)
        assertEquals(listOf("a", null), client.nullableTags().items)
        assertEquals(listOf(2, 4), client.boxes(listOf(Box(1), Box(2))).map { it.value })
    }

    // A program takes a generic model through the adapter its type arguments give.
    @Test
    fun programInput() = generic { client ->
        val limited by client.programs.creating(Query.Adapter(String.adapter), Int.adapter) {
            query -> Return(query.value.Length + query.limit)
        }

        assertEquals(3 + 2, limited(Query("abc", 2)))
    }

    // A program takes and returns a generic transfer model.
    @Test
    fun programTransfer() = generic { client ->
        val adapter = Slot.Adapter(Int.adapter)

        val next by client.programs.creating(adapter, adapter) { slot ->
            Return(Slot(slot.value + Literal(1), slot.label))
        }

        val result = next(Slot(1, "a"))

        assertEquals(2, result.value)
        assertEquals("a", result.label)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun generic(block: suspend (ShuttleClient<GenericClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(GenericServerEnvironment(), transport)
            val client = ShuttleClient(GenericClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
