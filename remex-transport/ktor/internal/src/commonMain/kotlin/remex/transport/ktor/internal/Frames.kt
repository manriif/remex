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
package remex.transport.ktor.internal

import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession

/**
 * The frames of a connection: the messages, each carrying how many the sender received, the
 * acknowledgments of what arrived, the end of the connection, and the handshake opening each
 * socket. A message is numbered by the order it was sent, so it carries no number.
 *
 * A message is its type, its values, then the count that its sender received, as a trailer read
 * from the end. The sender so writes the values straight into the frame, and adds the count once
 * they are written, see [FrameSink.toMessage]. Small messages that wait for the socket together
 * leave as one batch: each as it is, as a byte array.
 */
internal object Frames {

    const val MESSAGE: Byte = 0
    const val ACKNOWLEDGMENT: Byte = 1
    const val END: Byte = 2
    const val HELLO: Byte = 3
    const val WELCOME: Byte = 4
    const val BATCH: Byte = 5

    /**
     * The message between [start] and [end] of a frame: its values, read in place, and the count
     * that ends it.
     */
    fun message(frame: ByteArray, start: Int = 0, end: Int = frame.size): Message {
        var last = end
        var count = 0L
        var shift = 0

        do {
            check(last > start + 1 && shift < Long.SIZE_BITS) { "A message without its count" }

            val byte = frame[--last].toInt()

            count = count or ((byte and GROUP_MASK).toLong() shl shift)
            shift += GROUP_BITS
        } while (byte and MORE != 0)

        return Message(FrameSource(frame, position = start + 1, last), count)
    }

    /**
     * The frame of what waits for the socket: the one frame, or its messages as a batch.
     */
    fun framed(frames: List<ByteArray>): Frame {
        if (frames.size == 1) {
            return Frame.Binary(true, frames[0])
        }

        return binary(1 + frames.sumOf { batched(it.size) }) {
            writeByte(BATCH)
            frames.forEach { writeByteArray(it) }
        }
    }

    /**
     * What a message of [size] bytes takes in a batch.
     */
    fun batched(size: Int): Int = varLongSize(size.toLong()) + size

    /**
     * Gives each message of a batch, in order. No batch is over [MAX_BATCH], so a frame never
     * holds more messages than so few bytes can.
     */
    inline fun batch(frame: ByteArray, each: (Message) -> Unit) {
        check(frame.size <= MAX_BATCH) { "A batch of ${frame.size} bytes" }

        val messages = FrameSource(frame, position = 1)

        while (!messages.exhausted()) {
            val start = messages.skipByteArray()
            val message = message(frame, start, messages.position)

            check(frame[start] == MESSAGE) { "A batch holds messages only" }
            each(message)
        }
    }

    /**
     * The bytes of the frame telling how many messages this side received.
     */
    fun acknowledgment(received: Long): ByteArray = bytes(1 + varLongSize(received)) {
        writeByte(ACKNOWLEDGMENT)
        writeVarLong(received)
    }

    /**
     * The bytes of the frame ending the connection.
     */
    fun end(): ByteArray = byteArrayOf(END)

    fun handshake(type: Byte, token: ByteArray, received: Long, maxFrame: Long): Frame =
        binary(2 + token.size + varLongSize(received) + varLongSize(maxFrame)) {
            writeByte(type)
            writeByteArray(token)
            writeVarLong(received)
            writeVarLong(maxFrame)
        }

    private inline fun binary(size: Int, write: FrameSink.() -> Unit): Frame =
        Frame.Binary(true, bytes(size, write))

    // Built to its exact size, so the bytes go out without a copy.
    private inline fun bytes(size: Int, write: FrameSink.() -> Unit): ByteArray =
        FrameSink(size).apply(write).toByteArray()
}

/**
 * A received message, with how many messages its sender had received when it sent it.
 */
internal class Message(val source: FrameSource, val received: Long)

/**
 * The first frame that a socket received, from the client then from the server: the token of the
 * connection, empty for a new one, how many messages its sender received, and the largest frame
 * that its sender takes.
 */
public class Handshake(
    public val token: ByteArray,
    public val received: Long,
    public val maxFrame: Long
)

/**
 * Thrown when a server no longer has the connection of a token, and ends the socket instead of
 * welcoming it.
 */
public class ResumeRefusedException :
    IllegalStateException("The server no longer has the connection")

/**
 * Sends the hello of a client, the first frame of its socket: the [token] of the connection that
 * it resumes, empty for a new one, and how many messages the client [received].
 */
public suspend fun WebSocketSession.sendHello(token: ByteArray, received: Long): Unit =
    send(Frames.handshake(Frames.HELLO, token, received, maxFrameSize))

/**
 * Returns the answer of a server to a hello, which a socket starts with: the [token] of the
 * connection, and how many messages the server [received].
 */
public fun WebSocketSession.welcome(token: ByteArray, received: Long): Frame =
    Frames.handshake(Frames.WELCOME, token, received, maxFrameSize)

/**
 * Sends the end of the connection.
 */
public suspend fun WebSocketSession.sendEnd(): Unit = send(Frame.Binary(true, Frames.end()))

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

            Handshake(token, received = bytes.readVarLong(), maxFrame = bytes.readVarLong())
        }

        Frames.END -> throw ResumeRefusedException()
        else -> error("Expected a handshake")
    }
}

/**
 * The size of the token of a connection.
 */
public const val TOKEN_SIZE: Int = 16

// Messages up to the first size that wait for the socket together leave as one frame, up to the
// second size, since each frame costs the socket more than the copy of so few bytes.
internal const val BATCHED_MESSAGE = 1024
internal const val MAX_BATCH = 16 * 1024
