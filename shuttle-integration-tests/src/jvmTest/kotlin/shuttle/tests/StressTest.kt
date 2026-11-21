package shuttle.tests

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.count
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.Repeat
import shuttle.server.ShuttleServer
import kotlin.test.Test
import kotlin.test.assertEquals

// A remote server under load, with its default limits, which a usual program stays within.
class StressTest {

    // Many sessions at once, each calling over and over.
    @Test
    fun sessions() = served { transport ->
        coroutineScope {
            repeat(SESSIONS) { index ->
                launch {
                    val client = ShuttleClient(RoundTripClientEnvironment(), transport)

                    val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
                        Return(value * Literal(2))
                    }

                    try {
                        repeat(CALLS) { assertEquals(index * 2, doubled(index)) }
                    } finally {
                        client.close()
                    }
                }
            }
        }
    }

    // A large collection built by a program, and a long flow sent to the client.
    @Test
    fun largeCollections() = served { transport ->
        val client = ShuttleClient(RoundTripClientEnvironment(), transport)

        val built by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val numbers by MutableListOf(Int.adapter)

            Repeat(count) { index -> numbers.Add(index) }
            Return(numbers.Size)
        }

        val ticks by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                Repeat(count) { index -> collector.Emit(index) }
            }
        }

        try {
            assertEquals(LARGE, built(LARGE))
            assertEquals(LARGE, ticks(LARGE).count())
        } finally {
            client.close()
        }
    }

    private fun served(block: suspend (TestTransport) -> Unit) = runBlocking(Dispatchers.Default) {
        val transport = TestTransport()
        val server = ShuttleServer.remote(RoundTripServerEnvironment(), transport)

        try {
            block(transport)
        } finally {
            server.close()
            transport.close()
        }
    }
}

private const val SESSIONS = 100
private const val CALLS = 20
private const val LARGE = 100_000
