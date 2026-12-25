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

package remex.tests

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.Repeat
import remex.server.RemexServer
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.RemexTransportApi
import remex.transport.Sink
import java.util.Collections
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

// A remote server reads what its clients send without trusting it: messages broken at random
// only ever fail the session that sent them, never the server.
class FuzzTest {

    @Test
    fun mutated() = runBlocking(Dispatchers.Default) {
        val failures = Collections.synchronizedList(mutableListOf<Throwable>())

        val handler = CoroutineExceptionHandler { _, cause ->
            failures += cause
        }

        val transport = TestTransport()

        val server = RemexServer.remote(
            environment = RoundTripServerEnvironment(),
            transport = transport,
            coroutineContext = Dispatchers.Default + handler
        )

        try {
            val sessions = record(transport)
            val random = Random(SEED)

            repeat(CASES) {
                replay(transport, mutate(sessions.random(random), random))
            }

            assertEquals(6, doubled(transport))
            assertEquals(emptyList(), failures.toList())
        } finally {
            server.close()
            transport.close()
        }
    }

    // The messages valid sessions send.
    private suspend fun record(transport: ClientTransport): List<List<List<Any>>> {
        val recording = RecordingTransport(transport)
        val client = RemexClient(RoundTripClientEnvironment(), recording)

        try {
            val summed by client.programs.creating(Int.adapter, Int.adapter) { count ->
                var sum by 0
                val numbers by MutableListOf(Int.adapter)

                Repeat(count) { index ->
                    numbers.Add(index)
                    sum += index
                }

                Return(sum + numbers.Size)
            }

            val _ = summed(10)
            val _ = doubled(recording)
        } finally {
            client.close()
        }

        return recording.sessions
    }

    // Values changed, dropped or repeated, and messages cut short or left out.
    private fun mutate(session: List<List<Any>>, random: Random): List<List<Any>> =
        session.mapNotNull { message ->
            when (random.nextInt(8)) {
                0 -> null
                1 -> message.take(random.nextInt(message.size + 1))

                2 -> message.toMutableList().apply {
                    if (isNotEmpty()) {
                        val index = random.nextInt(size)
                        add(index, get(index))
                    }
                }

                in 3..5 -> message.map { value ->
                    if (random.nextInt(4) == 0) changed(value, random) else value
                }

                else -> message
            }
        }

    private fun changed(value: Any, random: Random): Any = when (value) {
        is Boolean -> !value
        is Byte -> random.nextInt().toByte()
        is Short -> listOf(0, -1, Short.MAX_VALUE.toInt(), random.nextInt()).random(random)
            .toShort()
        is Int -> listOf(0, -1, Int.MAX_VALUE, Int.MIN_VALUE, random.nextInt()).random(random)
        is Long -> listOf(0L, -1L, Long.MAX_VALUE, random.nextLong()).random(random)
        is Float -> Float.NaN
        is Double -> Double.NEGATIVE_INFINITY
        is Char -> Char(random.nextInt(0xFFFF))
        is String -> value.reversed() + random.nextInt()
        is ByteArray -> ByteArray(random.nextInt(4)) { random.nextInt().toByte() }
        else -> value
    }

    // Sends the messages over a connection of its own, then reads until the server ends it or
    // stops answering.
    private suspend fun replay(transport: ClientTransport, session: List<List<Any>>) {
        val connection = transport.connect()

        try {
            withTimeoutOrNull(REPLAY_TIMEOUT) {
                runCatching {
                    session.forEach { message -> connection.send { message.forEach { write(it) } } }

                    while (true) {
                        val _ = connection.receive()
                    }
                }
            }
        } finally {
            connection.close()
        }
    }
}

// Keeps the values of each message its connections send, connection by connection.
private class RecordingTransport(private val transport: ClientTransport) : ClientTransport {

    val sessions: MutableList<MutableList<List<Any>>> =
        Collections.synchronizedList(mutableListOf<MutableList<List<Any>>>())

    override suspend fun connect(): ClientConnection {
        val connection = transport.connect()
        val session = Collections.synchronizedList(mutableListOf<List<Any>>())

        sessions += session

        return object : ClientConnection by connection {

            override suspend fun send(message: Sink.() -> Unit) {
                val values = mutableListOf<Any>()

                connection.send { RecordingSink(this, values).message() }
                session += values
            }
        }
    }
}

internal class RecordingSink(
    private val sink: Sink,
    private val values: MutableList<Any>
) : Sink {

    override fun writeBoolean(value: Boolean) = sink.writeBoolean(value).also { values += value }

    override fun writeByte(value: Byte) = sink.writeByte(value).also { values += value }

    override fun writeShort(value: Short) = sink.writeShort(value).also { values += value }

    override fun writeInt(value: Int) = sink.writeInt(value).also { values += value }

    override fun writeLong(value: Long) = sink.writeLong(value).also { values += value }

    override fun writeFloat(value: Float) = sink.writeFloat(value).also { values += value }

    override fun writeDouble(value: Double) = sink.writeDouble(value).also { values += value }

    override fun writeChar(value: Char) = sink.writeChar(value).also { values += value }

    override fun writeString(value: String) = sink.writeString(value).also { values += value }

    override fun writeByteArray(value: ByteArray) =
        sink.writeByteArray(value).also { values += value }
}

private fun Sink.write(value: Any) {
    when (value) {
        is Boolean -> writeBoolean(value)
        is Byte -> writeByte(value)
        is Short -> writeShort(value)
        is Int -> writeInt(value)
        is Long -> writeLong(value)
        is Float -> writeFloat(value)
        is Double -> writeDouble(value)
        is Char -> writeChar(value)
        is String -> writeString(value)
        is ByteArray -> writeByteArray(value)
    }
}

private const val SEED = 42
private const val CASES = 300
private val REPLAY_TIMEOUT = 2.seconds
