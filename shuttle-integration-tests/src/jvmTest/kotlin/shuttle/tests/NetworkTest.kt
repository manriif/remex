package shuttle.tests

import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ShuttleServer
import shuttle.tests.lambda.LambdaClientService
import shuttle.tests.lambda.LambdaServerService
import shuttle.tests.lambda.progress
import shuttle.tests.stream.StreamClientService
import shuttle.tests.stream.StreamServerService
import shuttle.tests.stream.ticks
import shuttle.transport.ktor.client.KtorClientTransport
import shuttle.transport.ktor.server.KtorServerTransport
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// Shuttle over Ktor's test engine, its sockets dropped while it works. Calls, flows, callbacks
// and installs go on over the next socket, as if nothing dropped.
class NetworkTest {

    @Test
    fun flow() = network { client ->
        val indices = mutableListOf<Int>()

        client.ticks(5_000).collect { tick ->
            indices += tick.index

            if (tick.index == 1_000) {
                drop()
            }
        }

        assertEquals(List(5_000) { it }, indices)
        assertEquals(2, sockets.size)
    }

    // The answer of the client crosses after the socket it was asked over dropped.
    @Test
    fun callback() = network { client ->
        val reports = mutableListOf<Int>()

        val steps = client.progress(100) { done, _ ->
            reports += done

            if (done == 50) {
                drop()
            }
        }

        assertEquals(100, steps)
        assertEquals(List(100) { it + 1 }, reports)
        assertEquals(2, sockets.size)
    }

    // A program first run while the socket is down installs once the client resumes.
    @Test
    fun install() = network { client ->
        assertEquals(3, client.progress(3) { _, _ -> })
        drop()

        val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(value * Literal(2))
        }

        assertEquals(6, doubled(3))
        assertEquals(2, sockets.size)
    }

    // An idle client closes its socket, and its next call resumes over another.
    @Test
    fun idle() = network(idleTimeout = 50.milliseconds) { client ->
        assertEquals(3, client.progress(3) { _, _ -> })
        delay(300.milliseconds)

        assertEquals(3, client.progress(3) { _, _ -> })
        assertEquals(2, sockets.size)
    }

    // Sockets dropped again and again while programs install, flows cross and callbacks answer.
    @Test
    fun chaos() = network { client ->
        val dropping = launch {
            while (true) {
                delay(20.milliseconds)
                drop()
            }
        }

        // At least 100 rounds, and as many more as the sockets need to drop ten times.
        var round = 0

        while (round < 100 || sockets.size <= 10) {
            val shift = round
            val shifted by client.programs.creating(Int.adapter, Int.adapter) { value ->
                Return(value + Literal(shift))
            }

            assertEquals(shift + 1, shifted(1))
            assertEquals(List(500) { it }, client.ticks(500).map { it.index }.toList())
            assertEquals(10, client.progress(10) { _, _ -> })
            round++
        }

        dropping.cancel()
        assertTrue(sockets.size > 10, "${sockets.size} sockets")
    }

    // The server sockets, the last one carrying the connection.
    private val sockets = CopyOnWriteArrayList<DefaultWebSocketServerSession>()

    private fun drop() = sockets.last().cancel()

    private fun network(
        idleTimeout: Duration = Duration.INFINITE,
        block: suspend CoroutineScope.(ShuttleClient<NetworkClientEnvironment>) -> Unit
    ) = testApplication {
        val transport = KtorServerTransport<Unit>()

        application {
            install(WebSockets)

            routing {
                webSocket("/shuttle") {
                    sockets += this
                    transport.serve(this, Unit)
                }
            }
        }

        val server = ShuttleServer.remote(NetworkServerEnvironment(), transport)
        val http = createClient { install(ClientWebSockets) }

        val client = ShuttleClient(
            NetworkClientEnvironment(),
            KtorClientTransport(http, "/shuttle", idleTimeout = idleTimeout)
        )

        try {
            withTimeout(30.seconds) { block(client) }
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Environments
///////////////////////////////////////////////////////////////////////////

@ServerEnvironment(StreamServerService::class, LambdaServerService::class)
interface NetworkServerEnvironment

@ClientEnvironment(StreamClientService::class, LambdaClientService::class)
interface NetworkClientEnvironment
