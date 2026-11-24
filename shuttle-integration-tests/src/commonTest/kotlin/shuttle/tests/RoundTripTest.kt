package shuttle.tests

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.invocable.await
import shuttle.client.stdlib.dsl.CountOneBits
import shuttle.server.ShuttleServer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// A service called directly, the core service being program-only.
@Service(id = "test.DirectService")
interface DirectService {

    fun bits(value: Int): Int

    fun first(text: String): Char
}

@ClientService(DirectService::class)
class DirectClientService

@ServerService(DirectService::class)
class DirectServerService {

    override fun bits(value: Int): Int = value.countOneBits()

    override fun first(text: String): Char = text.first()
}

@ClientEnvironment(DirectClientService::class)
interface RoundTripClientEnvironment

@ServerEnvironment(DirectServerService::class)
interface RoundTripServerEnvironment

// A service the server does not offer.
@Service(id = "test.MissingService")
interface MissingService {

    fun ping()
}

@ClientService(MissingService::class)
class MissingClientService

@ClientEnvironment(MissingClientService::class)
interface MissingClientEnvironment

class RoundTripTest {

    @Test
    fun call() = roundTrip(RoundTripClientEnvironment()) { client ->
        val value: Int = 5
        assertEquals(2, client.bits(value))
    }

    @Test
    fun fault() = roundTrip(RoundTripClientEnvironment()) { client ->
        assertFailsWith<NoSuchElementException> {
            client.first("")
        }
    }

    @Test
    fun echo() = roundTrip(RoundTripClientEnvironment()) { client ->
        val greet by client.programs.creating {
            Echo("hello")
        }

        // The echoes wait for a collector, and complete with the call.
        val call = greet.call(Unit)

        call.await()
        assertEquals(listOf("hello"), call.echoes.toList())
    }

    // A program invoked from a coroutine runs in it and gives its output.
    @Test
    fun programInvoke() = roundTrip(RoundTripClientEnvironment()) { client ->
        val count by client.programs.creating(Int.adapter, Int.adapter) { value ->
            value.CountOneBits()
        }

        assertEquals(3, count(7))
    }

    @Test
    fun refusal() = roundTrip(MissingClientEnvironment()) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.ping()
        }

        assertTrue("test.MissingService" in failure.message.orEmpty())
    }
}

///////////////////////////////////////////////////////////////////////////
// Harness
///////////////////////////////////////////////////////////////////////////

// A client of the environment and a local server of the round-trip environment, both closed
// after the block.
internal fun <Services> roundTrip(
    factory: ClientEnvironmentFactory<Services>,
    block: suspend CoroutineScope.(ShuttleClient<Services>) -> Unit
): TestResult = runTest {
    val transport = TestTransport()
    val server = ShuttleServer.local(RoundTripServerEnvironment(), transport)
    val client = ShuttleClient(factory, transport)

    try {
        block(client)
    } finally {
        client.close()
        server.close()
        transport.close()
    }
}

internal fun roundTrip(
    block: suspend CoroutineScope.(ShuttleClient<RoundTripClientEnvironment>) -> Unit
): TestResult = roundTrip(RoundTripClientEnvironment(), block)
