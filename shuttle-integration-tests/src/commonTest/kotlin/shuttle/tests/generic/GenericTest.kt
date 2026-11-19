package shuttle.tests.generic

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.adapter.flow
import shuttle.client.stdlib.dsl.Count
import shuttle.client.stdlib.dsl.First
import shuttle.server.ShuttleServer
import shuttle.tests.generic.dsl.BoxLink
import shuttle.tests.generic.dsl.Echo
import shuttle.tests.generic.dsl.Gather
import shuttle.tests.generic.dsl.Linked
import shuttle.tests.generic.dsl.Open
import shuttle.tests.generic.dsl.Relink
import shuttle.tests.generic.dsl.Repeat
import shuttle.tests.generic.dsl.Tags
import shuttle.tests.generic.dsl.Tree
import shuttle.tests.generic.dsl.Unbox
import shuttle.tests.generic.dsl.Users
import shuttle.tests.generic.dsl.Weigh
import shuttle.tests.generic.dsl.Wrap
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

    // A field typed by a nullable type parameter is absent or holds a value of its argument, a
    // builtin, a nullable type or a model, both ways.
    @Test
    fun nullableTypeParameter() = generic { client ->
        assertEquals(null, client.linked(1, null).next)
        assertEquals(2, client.linked(1, 2).next)

        val relinked = client.relink(Link(3, 4))

        assertEquals(4, relinked.value)
        assertEquals(3, relinked.next)
        assertEquals(-1, client.relink(Link(3, null)).value)

        val strings = client.nullableLink(null, "b")

        assertEquals(null, strings.value)
        assertEquals("b", strings.next)
        assertEquals(2, client.boxLink(empty = false).next?.value)
        assertEquals(null, client.boxLink(empty = true).next)
    }

    // Programs read such a field like an optional, and build one from null too.
    @Test
    fun nullableTypeParameterPrograms() = generic { client ->
        val sum by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val linked by Linked(value, value + Literal(1))
            val relinked by Relink(Link.Transfer(value, Null(Int)))
            val boxed by BoxLink(Literal(false))

            Return(linked.next.OrElse(Literal(0)) + relinked.value + boxed.next.OrThrow().value)
        }

        assertEquals(2 - 1 + 2, sum(1))
    }

    // A generic function takes the adapter of each type argument, directly and in programs. The
    // server gives back the values it holds without knowing their types.
    @Test
    fun genericFunctions() = generic { client ->
        assertEquals(5, client.echo(Int.adapter, 5))
        assertEquals("a", client.echo(String.adapter, "a"))
        assertEquals(listOf("x", "x"), client.repeat(String.adapter, "x", 2))
        assertEquals(3, client.firstOrNull(Int.adapter, listOf(3, 4)))
        assertEquals(null, client.firstOrNull(Int.adapter, emptyList()))
        assertEquals(7, client.wrap(Int.adapter, 7).value)
        assertEquals("b", client.open(String.adapter, Box("b")))

        val described by client.programs.creating(Int.adapter, String.adapter) { count ->
            val echoed by Echo(String.adapter, Literal("e"))
            val boxed by Wrap(Int.adapter, count)
            val opened by Open(Int.adapter, boxed)
            val items by Gather(String.adapter, count) { index -> index.ToString() }

            val repeated by Repeat(String.adapter, Literal("r"), count)

            Return(echoed + opened.ToString() + repeated.Size.ToString() + items.First())
        }

        assertEquals("e22" + "0", described(2))
    }

    // A generic model holds a list of itself.
    @Test
    fun recursiveModel() = generic { client ->
        fun size(tree: Tree<Int>): Int = 1 + tree.children.sumOf { size(it) }

        assertEquals(8, size(client.tree(3)))

        val counted by client.programs.creating(Int.adapter, Int.adapter) { depth ->
            val tree by Tree(depth)
            Return(tree.children.Size + tree.children.First().children.Size)
        }

        assertEquals(3 + 0, counted(3))
    }

    // Models holding a list of themselves cross to the server too, generic ones included.
    @Test
    fun recursiveInputs() = generic { client ->
        val node = Node(1, listOf(Node(2, emptyList()), Node(3, listOf(Node(4, emptyList())))))

        assertEquals(1 + 2 + 3 + 4, client.weigh(node))
        assertEquals(3, client.count(Twig(1, listOf(Twig(2, listOf(Twig(3, emptyList())))))))

        val counted by client.programs.creating(Forest, Int.adapter) { forest ->
            val first = forest.shoots.First()
            Return(first.value + first.shoots.Size + first.shoots.First().shoots.Size)
        }

        val shoot = Shoot(5, listOf(Shoot(6, listOf(Shoot(7, emptyList()))), Shoot(8, emptyList())))
        assertEquals(5 + 2 + 1, counted(Forest(listOf(shoot))))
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
