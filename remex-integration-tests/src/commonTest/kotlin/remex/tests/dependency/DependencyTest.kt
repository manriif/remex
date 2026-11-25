package remex.tests.dependency

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.dependency.clock.dsl.Now
import remex.tests.dependency.clock.dsl.Start
import remex.tests.dependency.clock.now
import remex.tests.dependency.dsl.Elapsed
import remex.tests.dependency.dsl.Label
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
    private fun calendar(block: suspend (RemexClient<CalendarClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(
                CalendarServerEnvironment({ CalendarServerService() }),
                transport
            )

            val client = RemexClient(CalendarClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
