@file:Suppress("unused")

package remex.tests

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.ClientEnvironmentFactory
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.invocable.await
import remex.client.invocable.call
import remex.client.stdlib.dsl.CountOneBits
import remex.server.RemexServer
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
        val value = 5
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
        val call = greet.call()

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
    block: suspend CoroutineScope.(RemexClient<Services>) -> Unit
): TestResult = runTest {
    val transport = TestTransport()
    val server = RemexServer.local(RoundTripServerEnvironment(), transport)
    val client = RemexClient(factory, transport)

    try {
        block(client)
    } finally {
        client.close()
        server.close()
        transport.close()
    }
}

internal fun roundTrip(
    block: suspend CoroutineScope.(RemexClient<RoundTripClientEnvironment>) -> Unit
): TestResult = roundTrip(RoundTripClientEnvironment(), block)
