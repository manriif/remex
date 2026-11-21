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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import shuttle.transport.ClientTransport
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import shuttle.transport.ktor.Handshake
import shuttle.transport.ktor.ResumeRefusedException
import shuttle.transport.ktor.TOKEN_SIZE
import shuttle.transport.ktor.client.KtorClientTransport
import shuttle.transport.ktor.receiveHandshake
import shuttle.transport.ktor.sendHello
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// A client and a server over Ktor's test engine, which opens no port.
class KtorTransportTest {

    // Every value crosses as it was written, both ways.
    @Test
    fun values() = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send { writeAll() }
        served.send { writeAll() }

        listOf(served, connection).forEach { receiving ->
            val message = receiving.receive()

            assertEquals(true, message.readBoolean())
            assertEquals(Byte.MIN_VALUE, message.readByte())
            assertEquals(Short.MAX_VALUE, message.readShort())
            assertEquals(-42, message.readInt())
            assertEquals(Long.MIN_VALUE, message.readLong())
            assertEquals(Long.MAX_VALUE, message.readLong())
            assertEquals(1.5f, message.readFloat())
            assertEquals(Double.MAX_VALUE, message.readDouble())
            assertEquals('é', message.readChar())
            assertEquals("Shuttle ✓", message.readString())
            assertContentEquals(byteArrayOf(-1, 0, 127), message.readByteArray())
            assertTrue(message.exhausted())
        }
    }

    // Messages arrive in order, and each connection only gets its own.
    @Test
    fun order() = transports { client, server ->
        val first = client.connect()
        val firstServed = server.connections.first()
        val second = client.connect()
        val secondServed = server.connections.first()

        repeat(100) { index ->
            first.send { writeInt(index) }
            second.send { writeInt(-index) }
        }

        repeat(100) { index ->
            assertEquals(index, firstServed.receive().readInt())
            assertEquals(-index, secondServed.receive().readInt())
        }
    }

    // A closed side ends the other once its earlier messages are read.
    @Test
    fun closing() = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send { writeInt(1) }
        connection.close()

        assertEquals(1, served.receive().readInt())
        assertFailsWith<ConnectionClosedException> { served.receive() }
        assertFailsWith<ConnectionClosedException> { served.send { writeInt(2) } }
        assertFailsWith<ConnectionClosedException> { connection.send { writeInt(3) } }
    }

    // The server closing a connection ends it for the client.
    @Test
    fun serverClosing() = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        served.send { writeInt(1) }
        served.close()

        assertEquals(1, connection.receive().readInt())
        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    // Closing the transport ends its connections and refuses new ones.
    @Test
    fun transportClosing() = transports { client, server ->
        val connection = client.connect()
        val _ = server.connections.first()

        server.close()

        assertFailsWith<ConnectionClosedException> { connection.receive() }
        assertFailsWith<ConnectionClosedException> { client.connect() }
    }

    // A dropped socket loses no message: what it carried goes again over the next one, both ways,
    // in order and once. The connection keeps the metadata it opened with.
    @Test
    fun resumed() = transports { client, server ->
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

    // A connection whose client never comes back ends once the wait for it runs out.
    @Test
    fun expired() = transports(resumeTimeout = 100.milliseconds) { _, server ->
        val socket = http.webSocketSession("/shuttle")

        socket.sendHello(Handshake(ByteArray(0), 0))
        val _ = socket.receiveHandshake()
        val served = server.connections.first()

        socket.cancel()

        assertFailsWith<ConnectionClosedException> { served.receive() }
    }

    // A server ends a socket resuming a connection it does not have.
    @Test
    fun refused() = transports { _, _ ->
        val socket = http.webSocketSession("/shuttle")

        socket.sendHello(Handshake(ByteArray(TOKEN_SIZE), 0))
        assertFailsWith<ResumeRefusedException> { socket.receiveHandshake() }
    }

    // A message over the size limit closes its connection.
    @Test
    fun oversized() = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send { writeByteArray(ByteArray(MAX_MESSAGE_SIZE)) }

        assertFails { served.receive() }
        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    // A connection carries the call that opened it, and the metadata its route gave.
    @Test
    fun call() = transports { client, server ->
        val _ = client.connect()
        val served = server.connections.first()

        assertEquals("ada", served.call.request.headers["X-User"])
        assertEquals(1, served.metadata)
    }

    // A value read past the end fails, so does one written late.
    @Test
    fun misuse() = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()
        var sink: Sink? = null

        connection.send {
            writeByte(1)
            sink = this
        }

        assertFailsWith<IllegalStateException> { sink?.writeInt(1) }
        assertFails { served.receive().readInt() }
    }

    private fun Sink.writeAll() {
        writeBoolean(true)
        writeByte(Byte.MIN_VALUE)
        writeShort(Short.MAX_VALUE)
        writeInt(-42)
        writeLong(Long.MIN_VALUE)
        writeLong(Long.MAX_VALUE)
        writeFloat(1.5f)
        writeDouble(Double.MAX_VALUE)
        writeChar('é')
        writeString("Shuttle ✓")
        writeByteArray(byteArrayOf(-1, 0, 127))
    }

    // The server sockets, which a test drops, and the client the transport opens them with. Each
    // socket gives its number as the metadata of the connection it opens.
    private val sockets = mutableListOf<DefaultWebSocketServerSession>()
    private lateinit var http: HttpClient

    private fun transports(
        resumeTimeout: Duration = 30.seconds,
        block: suspend (ClientTransport, KtorServerTransport<Int>) -> Unit
    ) = testApplication {
        val server = KtorServerTransport<Int>(MAX_MESSAGE_SIZE.toLong(), resumeTimeout)

        application {
            install(WebSockets)

            routing {
                webSocket("/shuttle") {
                    sockets += this
                    server.serve(this, sockets.size)
                }
            }
        }

        http = createClient { install(ClientWebSockets) }
        val client = KtorClientTransport(http, "/shuttle") { headers.append("X-User", "ada") }

        try {
            withTimeout(10.seconds) { block(client, server) }
        } finally {
            server.close()
        }
    }
}

private const val MAX_MESSAGE_SIZE = 1024
