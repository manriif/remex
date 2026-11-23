package shuttle.tests.stdlib

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ProgramOutput
import shuttle.client.ShuttleClient
import shuttle.server.ShuttleServer
import shuttle.tests.RoundTripClientEnvironment
import shuttle.tests.RoundTripServerEnvironment
import shuttle.tests.TestTransport

// What a program gives for the stdlib functions it calls, as strings, which a test compares with
// what Kotlin gives for the same calls on the same platform.
@ProgramOutput
class Results(val values: List<String>)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

internal fun stdlib(
    block: suspend (ShuttleClient<RoundTripClientEnvironment>) -> Unit
): TestResult = runTest {
    val transport = TestTransport()
    val server = ShuttleServer.local(RoundTripServerEnvironment(), transport)
    val client = ShuttleClient(RoundTripClientEnvironment(), transport)

    try {
        block(client)
    } finally {
        client.close()
        server.close()
        transport.close()
    }
}
