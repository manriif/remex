package remex.transport.ktor.internal

import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession

/**
 * The frames of a connection: the messages, each carrying how many the sender received, the
 * acknowledgments of what arrived, the end of the connection, and the handshake opening each
 * socket. A message is numbered by the order it was sent, so it carries no number.
 */
internal object Frames {

    const val MESSAGE: Byte = 0
    const val ACKNOWLEDGMENT: Byte = 1
    const val END: Byte = 2
    const val HELLO: Byte = 3
    const val WELCOME: Byte = 4

    // Built to its exact size, so the bytes go out without a copy.
    fun message(received: Long, payload: ByteArray): Frame =
        binary(1 + varLongSize(received) + payload.size) {
            writeByte(MESSAGE)
            writeVarLong(received)
            write(payload)
        }

    fun acknowledgment(received: Long): Frame = binary(1 + varLongSize(received)) {
        writeByte(ACKNOWLEDGMENT)
        writeVarLong(received)
    }

    fun end(): Frame = binary(1) { writeByte(END) }

    fun handshake(type: Byte, token: ByteArray, received: Long): Frame =
        binary(2 + token.size + varLongSize(received)) {
            writeByte(type)
            writeByteArray(token)
            writeVarLong(received)
        }

    private inline fun binary(size: Int, write: FrameSink.() -> Unit): Frame =
        Frame.Binary(true, FrameSink(size).apply(write).toByteArray())
}

/**
 * The first frame of a socket, from the client then from the server: the token of the
 * connection, empty for a new one, and how many messages the sender received.
 */
public class Handshake(public val token: ByteArray, public val received: Long)

/**
 * Thrown when a server no longer has the connection of a token, and ends the socket instead of
 * welcoming it.
 */
public class ResumeRefusedException :
    IllegalStateException("The server no longer has the connection")

/**
 * Sends the hello of a client, the first frame of its socket.
 */
public suspend fun WebSocketSession.sendHello(handshake: Handshake): Unit =
    send(Frames.handshake(Frames.HELLO, handshake.token, handshake.received))

/**
 * Returns the answer of a server to a hello, which a socket starts with.
 */
public fun welcome(handshake: Handshake): Frame =
    Frames.handshake(Frames.WELCOME, handshake.token, handshake.received)

/**
 * Sends the end of the connection.
 */
public suspend fun WebSocketSession.sendEnd(): Unit = send(Frames.end())

/**
 * Receives the handshake that the other side opened the socket with.
 *
 * @throws ResumeRefusedException if the server refused the token, which it tells by ending the
 * socket
 */
public suspend fun WebSocketSession.receiveHandshake(): Handshake {
    val frame = incoming.receive()
    check(frame is Frame.Binary) { "Expected a binary frame" }

    val bytes = FrameSource(frame.data)

    return when (bytes.readByte()) {
        Frames.HELLO, Frames.WELCOME -> {
            val token = bytes.readByteArray()
            check(token.size <= TOKEN_SIZE) { "A token of ${token.size} bytes" }

            Handshake(token, bytes.readVarLong())
        }

        Frames.END -> throw ResumeRefusedException()
        else -> error("Expected a handshake")
    }
}

/**
 * The size of the token of a connection.
 */
public const val TOKEN_SIZE: Int = 16
