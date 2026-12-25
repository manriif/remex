/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.tests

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
import remex.annotation.ClientEnvironment
import remex.annotation.ServerEnvironment
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.tests.lambda.LambdaClientService
import remex.tests.lambda.LambdaServerService
import remex.tests.lambda.progress
import remex.tests.stream.StreamClientService
import remex.tests.stream.StreamServerService
import remex.tests.stream.ticks
import remex.transport.ktor.client.KtorClientTransport
import remex.transport.ktor.server.KtorServerTransport
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets

// Remex over Ktor's test engine, its sockets dropped while it works. Calls, flows, callbacks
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
        block: suspend CoroutineScope.(RemexClient<NetworkClientEnvironment>) -> Unit
    ) = testApplication {
        val transport = KtorServerTransport<Unit>()

        application {
            install(WebSockets)

            routing {
                webSocket("/remex") {
                    sockets += this
                    transport.serve(this, Unit)
                }
            }
        }

        val server = RemexServer.remote(NetworkServerEnvironment(), transport)
        val http = createClient { install(ClientWebSockets) }

        val client = RemexClient(
            NetworkClientEnvironment(),
            KtorClientTransport(http, "/remex", idleTimeout = idleTimeout)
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
