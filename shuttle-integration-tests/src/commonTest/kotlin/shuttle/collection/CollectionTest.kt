package shuttle.collection

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.collection.dsl.Sum
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionTest {

    // Lists, sets and arrays are iterated as flows, and a list passes to a function as one.
    @Test
    fun program() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            var count by Mutable(0)
            var area by Mutable(0)

            For(batch.names) { _, _ ->
                count += Literal(1)
            }

            For(batch.words) { _, _ ->
                count += Literal(1)
            }

            For(batch.points) { _, point ->
                area += point.x * point.y
            }

            Return(Total(Sum(batch.values), count, area))
        }

        val batch = Batch(
            values = listOf(4, 5, 6),
            names = setOf("a", "b"),
            words = arrayOf("x"),
            points = listOf(Point(2, 3), Point(4, 2))
        )

        val result = total(batch).await()

        assertEquals(15, result.sum)
        assertEquals(3, result.count)
        assertEquals(14, result.area)
    }

    // An empty collection is an empty flow.
    @Test
    fun empty() = collection { client ->
        val total by client.programs.creating(Batch, Total) { batch ->
            Return(Total(Sum(batch.values), Literal(0), Literal(0)))
        }

        val batch = Batch(emptyList(), emptySet(), emptyArray(), emptyList())

        assertEquals(0, total(batch).await().sum)
    }

    private fun collection(block: suspend (ShuttleClient<CollectionClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(CollectionServerEnvironment(), transport)
            val client = ShuttleClient(CollectionClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
