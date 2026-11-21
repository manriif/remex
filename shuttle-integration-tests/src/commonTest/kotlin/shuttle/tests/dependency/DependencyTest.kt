package shuttle.tests.dependency

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.tests.dependency.clock.dsl.Now
import shuttle.tests.dependency.clock.dsl.Start
import shuttle.tests.dependency.clock.now
import shuttle.tests.dependency.dsl.Elapsed
import shuttle.tests.dependency.dsl.Label
import kotlin.test.Test
import kotlin.test.assertEquals

class DependencyTest {

    // The environment reaches the clock through the calendar.
    @Test
    fun directCall() = calendar { client ->
        assertEquals(42, client.now())
    }

    // A program mixes both services, and passes a clock resource to the calendar.
    @Test
    fun program() = calendar { client ->
        val moment by client.programs.creating(Moment) {
            Return(Moment(Label(Now()), Elapsed(Start())))
        }

        val result = moment(Unit)

        assertEquals("at 42", result.label)
        assertEquals(7, result.elapsed)
    }

    // The server environment builds the clock itself.
    private fun calendar(block: suspend (ShuttleClient<CalendarClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = ShuttleServer.local(
                CalendarServerEnvironment({ CalendarServerService() }),
                transport
            )

            val client = ShuttleClient(CalendarClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
