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

package remex.tests.wire

import remex.internal.session.MessageKind
import remex.tests.RecordingSink
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.RemexTransportApi
import remex.transport.Sink
import remex.transport.Source
import java.util.Collections

/**
 * Records what a client sends and what it reads of what it receives, one line per message: its
 * kind, then each value with its type.
 *
 * The handshake is left out, and so is what follows the identifier of an installed program:
 * both follow every declaration of the services and every instruction, so they would pin the
 * whole code base. The two directions are kept apart, since each one is in the order of its
 * sender while their interleaving follows the scheduling. So does the split of the elements of a
 * flow between two messages, which are shown as one.
 */
internal class WireRecorder(private val transport: ClientTransport) : ClientTransport {

    private val sentMessages = Collections.synchronizedList(mutableListOf<MutableList<Any>>())
    private val receivedMessages = Collections.synchronizedList(mutableListOf<MutableList<Any>>())

    /**
     * The messages that the client sent, in their order.
     */
    val sent: List<String>
        get() = merged(sentMessages.drop(1)).map(::line)

    /**
     * The messages that the client received, in their order, each with the values that it read.
     */
    val received: List<String>
        get() = receivedMessages.drop(1).map(::line)

    override suspend fun connect(): ClientConnection {
        val connection = transport.connect()

        return object : ClientConnection by connection {

            // The line takes its place before the message leaves, so that it never comes after
            // a later one.
            override suspend fun send(message: Sink.() -> Unit) {
                val values = Collections.synchronizedList(mutableListOf<Any>())

                sentMessages += values
                connection.send { RecordingSink(this, values).message() }
            }

            override suspend fun receive(): Source {
                val source = connection.receive()
                val values = Collections.synchronizedList(mutableListOf<Any>())

                receivedMessages += values
                return RecordingSource(source, values)
            }
        }
    }

    // The elements of a flow leave in one message or in several, as the sender finds them. Two
    // messages in a row for the same flow read as one: the counts add up, the elements follow
    // each other, and the status is the last one.
    private fun merged(messages: List<List<Any>>): List<List<Any>> {
        val result = mutableListOf<List<Any>>()

        for (message in messages) {
            val last = result.lastOrNull()

            if (last != null && isElements(last) && message.take(3) == last.take(3)) {
                val count = (last[3] as Int) + (message[3] as Int)
                val elements = last.subList(4, last.lastIndex) +
                    message.subList(4, message.lastIndex)

                result[result.lastIndex] = last.take(3) + count + elements + message.last()
            } else {
                result += message
            }
        }

        return result
    }

    private fun isElements(message: List<Any>): Boolean =
        (message.first() as Byte).toUByte() == MessageKind.StreamElements.code

    private fun line(values: List<Any>): String {
        val kind = MessageKind.entries.first { it.code == (values.first() as Byte).toUByte() }
        val shown = if (kind == Install) values.subList(1, 2) else values.drop(1)

        return (listOf(kind.name) + shown.map(::text)).joinToString(" | ")
    }

    private fun text(value: Any): String = when (value) {
        is String -> "String \"$value\""
        is Char -> "Char '$value'"
        is ByteArray -> "ByteArray of ${value.size}"
        else -> "${value::class.simpleName} $value"
    }
}

private class RecordingSource(
    private val source: Source,
    private val values: MutableList<Any>
) : Source {

    override fun exhausted(): Boolean = source.exhausted()

    override fun readBoolean(): Boolean = source.readBoolean().also { values += it }

    override fun readByte(): Byte = source.readByte().also { values += it }

    override fun readShort(): Short = source.readShort().also { values += it }

    override fun readInt(): Int = source.readInt().also { values += it }

    override fun readLong(): Long = source.readLong().also { values += it }

    override fun readFloat(): Float = source.readFloat().also { values += it }

    override fun readDouble(): Double = source.readDouble().also { values += it }

    override fun readChar(): Char = source.readChar().also { values += it }

    override fun readString(): String = source.readString().also { values += it }

    override fun readByteArray(): ByteArray = source.readByteArray().also { values += it }
}
