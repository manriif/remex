package shuttle

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.Service
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.service.countOneBits
import shuttle.client.service.first
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@ClientEnvironment
interface RoundTripClientEnvironment

@ServerEnvironment
interface RoundTripServerEnvironment

// A service the server does not offer.
@Service(
    id = "test.MissingService",
    functions = [Function("ping", Unit::class, Unit::class)]
)
interface MissingService

@ClientService(MissingService::class)
abstract class MissingClientService

@ClientEnvironment(MissingClientService::class)
interface MissingClientEnvironment

class RoundTripTest {

    @Test
    fun call() = roundTrip(RoundTripClientEnvironment) { client ->
        val value: Int = 5
        assertEquals(2, client.countOneBits(value).await())
    }

    @Test
    fun fault() = roundTrip(RoundTripClientEnvironment) { client ->
        assertFailsWith<NoSuchElementException> {
            client.first("").await()
        }
    }

    @Test
    fun echo() = roundTrip(RoundTripClientEnvironment) { client ->
        val greet by client.programs.creating {
            Echo("hello")
        }

        val invocation = greet(Unit)

        val echo = async(start = CoroutineStart.UNDISPATCHED) {
            invocation.echoes.first()
        }

        invocation.await()
        assertEquals("hello", echo.await())
    }

    @Test
    fun refusal() = roundTrip(MissingClientEnvironment) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.ping().await()
        }

        assertTrue("test.MissingService" in failure.message.orEmpty())
    }

    private fun <Services> roundTrip(
        factory: ClientEnvironmentFactory<Services>,
        block: suspend CoroutineScope.(ShuttleClient<Services>) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(RoundTripServerEnvironment(), transport)
        val client = ShuttleClient(factory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
