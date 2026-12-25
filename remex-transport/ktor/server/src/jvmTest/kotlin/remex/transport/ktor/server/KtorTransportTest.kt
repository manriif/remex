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
@file:OptIn(RemexTransportApi::class)

package remex.transport.ktor.server

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import remex.transport.ClientTransport
import remex.transport.Connection
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.conformance.TransportConformance
import remex.transport.ktor.client.KtorClientTransport
import remex.transport.ktor.internal.ResumeRefusedException
import remex.transport.ktor.internal.TOKEN_SIZE
import remex.transport.ktor.internal.receiveHandshake
import remex.transport.ktor.internal.sendHello
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets

private const val MAX_MESSAGE_SIZE = 1024

// How many coroutines send at once in a burst, and how many messages each.
private const val SENDERS = 8
private const val BURST = 200

// A client and a server over Ktor's test engine, which opens no port.
class KtorTransportTest : TransportConformance<KtorServerTransport<Int>>() {

    override fun transports(block: suspend (ClientTransport, KtorServerTransport<Int>) -> Unit) =
        ktor(block = block)

    // A dropped socket loses no message: what it carried goes again over the next one, both ways,
    // in order and once. The connection keeps the metadata it opened with.
    @Test
    fun resumed() = ktor { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        repeat(50) { index -> connection.send { writeInt(index) } }
        repeat(50) { assertEquals(it, served.receive().readInt()) }

        sockets.last().cancel()

        repeat(50) { index -> connection.send { writeInt(50 + index) } }
        served.send { writeInt(-1) }

        repeat(50) { assertEquals(50 + it, served.receive().readInt()) }
        assertEquals(-1, connection.receive().readInt())
        assertEquals(2, sockets.size)
        assertEquals(1, served.metadata)
    }

    // What the server sends while its client is away crosses once the client resumes, and the
    // wait for that resume never ends the connection after.
    @Test
    fun away() = ktor(resumeTimeout = 1.seconds) { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        refusing = true
        sockets.last().cancel()
        delay(100.milliseconds)

        repeat(10) { index -> served.send { writeInt(index) } }
        refusing = false

        repeat(10) { assertEquals(it, connection.receive().readInt()) }
        delay(1500.milliseconds)

        connection.send { writeInt(-1) }
        assertEquals(-1, served.receive().readInt())
    }

    // An idle client closes its socket, and resumes over another once active again.
    @Test
    fun idle() = ktor(idleTimeout = 50.milliseconds) { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.onIdle()
        delay(300.milliseconds)
        connection.onActive()

        connection.send { writeInt(1) }
        assertEquals(1, served.receive().readInt())
        assertEquals(2, sockets.size)
    }

    // A client idle for longer than the server waits finds its connection ended.
    @Test
    fun idleTooLong() = ktor(
        resumeTimeout = 100.milliseconds,
        idleTimeout = 50.milliseconds
    ) { client, _ ->
        val connection = client.connect()

        connection.onIdle()
        delay(500.milliseconds)
        connection.onActive()

        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    // A side whose messages the other stops acknowledging waits for room instead of keeping all
    // it sends, until the connection ends.
    @Test
    fun window() = ktor(resumeTimeout = 100.milliseconds) { _, server ->
        val socket = http.webSocketSession("/remex")

        socket.sendHello(ByteArray(0), 0)
        val _ = socket.receiveHandshake()
        val served = server.connections.first()

        supervisorScope {
            val sending = async {
                repeat(100) { served.send { writeByteArray(ByteArray(1024 * 1024)) } }
            }

            delay(500.milliseconds)
            assertTrue(sending.isActive)

            socket.cancel()
            assertFailsWith<ConnectionClosedException> { sending.await() }
        }
    }

    // A connection whose client never comes back ends once the wait for it runs out.
    @Test
    fun expired() = ktor(resumeTimeout = 100.milliseconds) { _, server ->
        val socket = http.webSocketSession("/remex")

        socket.sendHello(ByteArray(0), 0)
        val _ = socket.receiveHandshake()
        val served = server.connections.first()

        socket.cancel()

        assertFailsWith<ConnectionClosedException> { served.receive() }
    }

    // A hello that opens a connection tells no received message. One that does opens none.
    @Test
    fun countedHello() = ktor { _, server ->
        val socket = http.webSocketSession("/remex")

        socket.sendHello(ByteArray(0), 1)

        assertFails { socket.receiveHandshake() }
        assertNull(withTimeoutOrNull(100.milliseconds) { server.connections.first() })
    }

    // A server ends a socket resuming a connection it does not have.
    @Test
    fun refused() = ktor { _, _ ->
        val socket = http.webSocketSession("/remex")

        socket.sendHello(ByteArray(TOKEN_SIZE), 0)
        assertFailsWith<ResumeRefusedException> { socket.receiveHandshake() }
    }

    // Messages sent at once leave together, in frames no larger than the other side takes, and
    // arrive in the order of their sender, both ways.
    @Test
    fun burst() = ktor { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        burst(from = connection, to = served, large = MAX_MESSAGE_SIZE - 100)
        burst(from = served, to = connection, large = 3 * MAX_MESSAGE_SIZE)
    }

    // Small messages, and a large one among them now and then.
    private suspend fun burst(from: Connection, to: Connection, large: Int) {
        coroutineScope {
            repeat(SENDERS) { sender ->
                launch(Dispatchers.Default) {
                    repeat(BURST) { index ->
                        from.send {
                            writeInt(sender)
                            writeInt(index)
                            writeByteArray(ByteArray(if (index % 10 == 0) large else index % 7))
                        }
                    }
                }
            }
        }

        val next = IntArray(SENDERS)

        repeat(SENDERS * BURST) {
            val message = to.receive()
            val index = next[message.readInt()]++

            assertEquals(index, message.readInt())
            assertEquals(if (index % 10 == 0) large else index % 7, message.readByteArray().size)
            assertTrue(message.exhausted())
        }
    }

    // A message over the size limit closes its connection.
    @Test
    fun oversized() = ktor { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send { writeByteArray(ByteArray(MAX_MESSAGE_SIZE)) }

        assertFails { served.receive() }
        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    // The route reads the headers that the client added to the call, and the connection keeps the
    // metadata that the route gave.
    @Test
    fun call() = ktor { client, server ->
        val _ = client.connect()
        val served = server.connections.first()

        assertEquals("ada", sockets.single().call.request.headers["X-User"])
        assertEquals(1, served.metadata)
    }

    // A request that suspends, like to wait for a token, opens no socket meanwhile. The socket
    // that resumes the connection runs the request again.
    @Test
    fun suspendingRequest() = ktor(user = null) { client, server ->
        coroutineScope {
            val connecting = async { client.connect() }

            delay(50.milliseconds)
            assertTrue(sockets.isEmpty())
            assertTrue(user.complete("ada"))

            val connection = connecting.await()
            val served = server.connections.first()

            sockets.last().cancel()
            connection.send { writeInt(1) }

            assertEquals(1, served.receive().readInt())
            assertEquals(listOf("ada", "ada"), sockets.map { it.call.request.headers["X-User"] })
        }
    }

    // The server sockets, which a test drops, and the client the transport opens them with. Each
    // socket gives its number as the metadata of the connection it opens. A refusing server closes
    // the sockets it gets. The request of each socket waits for the user that it names.
    private val sockets = CopyOnWriteArrayList<DefaultWebSocketServerSession>()
    private val user = CompletableDeferred<String>()
    private lateinit var http: HttpClient

    @Volatile
    private var refusing = false

    private fun ktor(
        resumeTimeout: Duration = 30.seconds,
        idleTimeout: Duration = Duration.INFINITE,
        user: String? = "ada",
        block: suspend (ClientTransport, KtorServerTransport<Int>) -> Unit
    ) = testApplication {
        val server = KtorServerTransport<Int>(MAX_MESSAGE_SIZE.toLong(), resumeTimeout)

        application {
            install(WebSockets)

            routing {
                webSocket("/remex") {
                    sockets += this

                    if (!refusing) {
                        server.serve(this, sockets.size)
                    }
                }
            }
        }

        http = createClient { install(ClientWebSockets) }

        val client = KtorClientTransport(http, "/remex", idleTimeout = idleTimeout) {
            headers.append("X-User", this@KtorTransportTest.user.await())
        }

        if (user != null) {
            val _ = this@KtorTransportTest.user.complete(user)
        }

        try {
            withTimeout(10.seconds) { block(client, server) }
        } finally {
            server.close()
        }
    }
}
