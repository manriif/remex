package shuttle.property

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.property.dsl.Count
import shuttle.property.dsl.Counter
import shuttle.property.dsl.Label
import shuttle.property.dsl.Limit
import shuttle.property.dsl.Read
import shuttle.property.dsl.SetLimit
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class PropertyTest {

    // A direct call sets a var like Kotlin's setter.
    @Test
    fun direct() = properties { client ->
        client.setLimit(5)
        assertEquals(5, client.limit())
    }

    // A namespace object only names its functions, the client is the context.
    @Test
    fun namespace() = properties { client ->
        with(client) {
            Settings.setLabel("direct")
            assertEquals("direct", Settings.label())
        }
    }

    // Programs assign a var with a receiver, and set one without through its function.
    @Test
    fun programs() = properties { client ->
        val updated by client.programs.creating(String.adapter, String.adapter) { text ->
            Settings.Label = text
            SetLimit(Literal(9L))

            val counter by Counter()
            counter.Count = counter.Count + Literal(2)

            Return(Settings.Label + Limit().ToString() + counter.Count.ToString() + counter.Read())
        }

        assertEquals("set92100", updated("set"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun properties(block: suspend (ShuttleClient<PropertyClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val environment = PropertyServerEnvironment(PropertyServerService())
            val server = ShuttleServer(environment, transport)
            val client = ShuttleClient(PropertyClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
