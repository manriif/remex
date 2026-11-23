package shuttle.transport.ktor

import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import kotlinx.io.Buffer
import kotlinx.io.readByteArray

// The frames of a connection: the messages, each carrying how many the sender received, the
// acknowledgments of what arrived, the end of the connection, and the handshake opening each
// socket. A message is numbered by the order it was sent, so it carries no number.
internal object Frames {

    const val MESSAGE: Byte = 0
    const val ACKNOWLEDGMENT: Byte = 1
    const val END: Byte = 2
    const val HELLO: Byte = 3
    const val WELCOME: Byte = 4

    fun message(received: Long, payload: ByteArray): Frame = binary {
        writeByte(MESSAGE)
        writeLong(received)
        write(payload)
    }

    fun acknowledgment(received: Long): Frame = binary {
        writeByte(ACKNOWLEDGMENT)
        writeLong(received)
    }

    fun end(): Frame = binary { writeByte(END) }

    fun handshake(type: Byte, token: ByteArray, received: Long): Frame = binary {
        writeByte(type)
        writeInt(token.size)
        write(token)
        writeLong(received)
    }

    private inline fun binary(write: Buffer.() -> Unit): Frame =
        Frame.Binary(true, Buffer().apply(write).readByteArray())
}

// The first frame of a socket, from the client then from the server: the token of the
// connection, empty for a new one, and how many messages the sender received.
public class Handshake(public val token: ByteArray, public val received: Long)

// A server missing the connection of a token ends the socket instead of welcoming it.
public class ResumeRefusedException :
    IllegalStateException("The server no longer has the connection")

public suspend fun WebSocketSession.sendHello(handshake: Handshake): Unit =
    send(Frames.handshake(Frames.HELLO, handshake.token, handshake.received))

// The answer of a server to a hello, which a socket starts with.
public fun welcome(handshake: Handshake): Frame =
    Frames.handshake(Frames.WELCOME, handshake.token, handshake.received)

public suspend fun WebSocketSession.sendEnd(): Unit = send(Frames.end())

// The handshake the other side opened the socket with. The welcome of a server refusing a token
// is the end of the socket.
public suspend fun WebSocketSession.receiveHandshake(): Handshake {
    val frame = incoming.receive()
    check(frame is Frame.Binary) { "Expected a binary frame" }

    val bytes = Buffer().apply { write(frame.data) }

    return when (bytes.readByte()) {
        Frames.HELLO, Frames.WELCOME -> {
            val size = bytes.readInt()
            check(size in 0..TOKEN_SIZE) { "A token of $size bytes" }

            Handshake(bytes.readByteArray(size), bytes.readLong())
        }

        Frames.END -> throw ResumeRefusedException()
        else -> error("Expected a handshake")
    }
}

// The size of the token of a connection.
public const val TOKEN_SIZE: Int = 16
