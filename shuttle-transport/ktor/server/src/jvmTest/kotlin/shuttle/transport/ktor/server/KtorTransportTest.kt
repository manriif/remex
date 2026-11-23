package shuttle.transport.ktor.server

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import shuttle.transport.ClientTransport
import shuttle.transport.ConnectionClosedException
import shuttle.transport.conformance.TransportConformance
import shuttle.transport.ktor.Handshake
import shuttle.transport.ktor.ResumeRefusedException
import shuttle.transport.ktor.TOKEN_SIZE
import shuttle.transport.ktor.client.KtorClientTransport
import shuttle.transport.ktor.receiveHandshake
import shuttle.transport.ktor.sendHello
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// A client and a server over Ktor's test engine, which opens no port.
class KtorTransportTest : TransportConformance<KtorServerTransport<Int>>() {

    override fun transports(block: suspend (ClientTransport, KtorServerTransport<Int>) -> Unit) =
        ktor(block = block)

    // A closed transport refuses new connections.
    @Test
    fun closedTransport() = ktor { client, server ->
        server.close()

        assertFailsWith<ConnectionClosedException> { client.connect() }
    }

    // A dropped socket loses no message: what it carried goes again over the next one, both ways,
    // in order and once. The connection keeps the metadata it opened with.
    @Test
    fun resumed() = ktor { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        repeat(50) { index -> connection.send { writeInt(index) } }
        repeat(50) { index -> assertEquals(index, served.receive().readInt()) }

        sockets.last().cancel()

        repeat(50) { index -> connection.send { writeInt(50 + index) } }
        served.send { writeInt(-1) }

        repeat(50) { index -> assertEquals(50 + index, served.receive().readInt()) }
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

        repeat(10) { index -> assertEquals(index, connection.receive().readInt()) }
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
        val socket = http.webSocketSession("/shuttle")

        socket.sendHello(Handshake(ByteArray(0), 0))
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
        val socket = http.webSocketSession("/shuttle")

        socket.sendHello(Handshake(ByteArray(0), 0))
        val _ = socket.receiveHandshake()
        val served = server.connections.first()

        socket.cancel()

        assertFailsWith<ConnectionClosedException> { served.receive() }
    }

    // A server ends a socket resuming a connection it does not have.
    @Test
    fun refused() = ktor { _, _ ->
        val socket = http.webSocketSession("/shuttle")

        socket.sendHello(Handshake(ByteArray(TOKEN_SIZE), 0))
        assertFailsWith<ResumeRefusedException> { socket.receiveHandshake() }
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

    // A connection carries the call that opened it, and the metadata its route gave.
    @Test
    fun call() = ktor { client, server ->
        val _ = client.connect()
        val served = server.connections.first()

        assertEquals("ada", served.call.request.headers["X-User"])
        assertEquals(1, served.metadata)
    }

    // The server sockets, which a test drops, and the client the transport opens them with. Each
    // socket gives its number as the metadata of the connection it opens. A refusing server closes
    // the sockets it gets.
    private val sockets = CopyOnWriteArrayList<DefaultWebSocketServerSession>()
    private lateinit var http: HttpClient

    @Volatile
    private var refusing = false

    private fun ktor(
        resumeTimeout: Duration = 30.seconds,
        idleTimeout: Duration = Duration.INFINITE,
        block: suspend (ClientTransport, KtorServerTransport<Int>) -> Unit
    ) = testApplication {
        val server = KtorServerTransport<Int>(MAX_MESSAGE_SIZE.toLong(), resumeTimeout)

        application {
            install(WebSockets)

            routing {
                webSocket("/shuttle") {
                    sockets += this

                    if (!refusing) {
                        server.serve(this, sockets.size)
                    }
                }
            }
        }

        http = createClient { install(ClientWebSockets) }
        val client = KtorClientTransport(http, "/shuttle", idleTimeout = idleTimeout) {
            headers.append("X-User", "ada")
        }

        try {
            withTimeout(10.seconds) { block(client, server) }
        } finally {
            server.close()
        }
    }
}

private const val MAX_MESSAGE_SIZE = 1024
