package shuttle.dependency

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.dependency.clock.dsl.Now
import shuttle.dependency.clock.dsl.Start
import shuttle.dependency.clock.now
import shuttle.dependency.dsl.Elapsed
import shuttle.dependency.dsl.Label
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals

class DependencyTest {

    // The environment reaches the clock through the calendar.
    @Test
    fun directCall() = calendar { client ->
        assertEquals(42, client.now().await())
    }

    // A program mixes both services, and passes a clock resource to the calendar.
    @Test
    fun program() = calendar { client ->
        val moment by client.programs.creating(Moment) {
            Return(Moment(Now().Label(), Start().Elapsed()))
        }

        val result = moment(Unit).await()

        assertEquals("at 42", result.label)
        assertEquals(7, result.elapsed)
    }

    // The server environment builds the clock itself.
    private fun calendar(block: suspend (ShuttleClient<CalendarClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val server = ShuttleServer(CalendarServerEnvironment(CalendarServerService()), transport)
            val client = ShuttleClient(CalendarClientEnvironment, transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
