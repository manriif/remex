package shuttle.tests.hook

import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.tests.hook.dsl.Counts
import shuttle.tests.hook.dsl.Entries
import shuttle.tests.hook.dsl.Log
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HookTest {

    // A flow collected for long observes the changes the same session makes meanwhile, through
    // the same resource.
    @Test
    fun observeWhileUsing() = hooks { client ->
        val channel = client.open()

        val values = client.updates(channel)
            .onEach { value ->
                if (value == 0) {
                    client.send(channel, 1)
                    client.send(channel, 2)
                    client.send(channel, 3)
                }
            }
            .take(4)
            .toList()

        assertEquals(listOf(0, 1, 2, 3), values)

        client.send(channel, 4)
        channel.close()
    }

    // A flow on a namespace object, collected directly and by a program.
    @Test
    fun namespaceFlow() = hooks { client ->
        assertEquals(listOf(0, 2, 4), with(client) { Hub.counts(5, step = 2) }.toList())

        val summed by client.programs.creating(Int.adapter, Int.adapter) { limit ->
            var total by 0

            For(Hub.Counts(limit)) { _, value ->
                total = total + value
            }

            Return(total)
        }

        assertEquals(0 + 1 + 2 + 3, summed(4))
    }

    // A returned flow cannot keep a handle the program got before it, the handle never leaving
    // the server. Got inside the flow, the handle is read again at each collection.
    @Test
    fun returnedFlowOfHandle() = hooks { client ->
        val direct by client.programs.creating(Opened, Entries) { input ->
            Entries(input.channel.Log.Entries())
        }

        val failure = assertFailsWith<Throwable> {
            direct(Opened(client.open())).values.toList()
        }

        assertTrue("inside the flow" in failure.message.orEmpty(), failure.message)

        val produced by client.programs.creating(Opened, Entries) { input ->
            Entries(
                Produce(Int.adapter) { collector ->
                    For(input.channel.Log.Entries()) { _, entry -> collector.Emit(entry) }
                }
            )
        }

        assertEquals(listOf(1, 2, 3), produced(Opened(client.open())).values.toList())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun hooks(block: suspend (ShuttleClient<HookClientEnvironment>) -> Unit) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(HookServerEnvironment(), transport)
        val client = ShuttleClient(HookClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
