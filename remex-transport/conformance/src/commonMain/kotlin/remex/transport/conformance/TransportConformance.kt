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
package remex.transport.conformance

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestResult
import remex.transport.ClientTransport
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.ServerTransport
import remex.transport.Sink
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The tests of what every transport does, which the client and the server of Remex rely on.
 *
 * The tests of a transport extend it, and tell how to connect a client transport to a server
 * transport. Each test of the suite then runs as a test of that class, on every target of its
 * module, beside the tests of what only that transport does:
 *
 * ```kotlin
 * class PipeTransportTest : TransportConformance<PipeTransport>() {
 *
 *     override fun transports(block: suspend (ClientTransport, PipeTransport) -> Unit) = runTest {
 *         val transport = PipeTransport()
 *
 *         try {
 *             block(transport, transport)
 *         } finally {
 *             transport.close()
 *         }
 *     }
 * }
 * ```
 *
 * On the JVM and on Android, the tests of the suite are JUnit 4 tests.
 *
 * @param S the type of the server transport, which the suite closes to check what its clients
 * then get
 */
@OptIn(RemexTransportApi::class)
public abstract class TransportConformance<S> where S : ServerTransport<*>, S : AutoCloseable {

    /**
     * Runs the block over a client and a server transport connected to each other, then closes
     * both. Each test calls it once, so each test gets transports of its own.
     */
    protected abstract fun transports(block: suspend (ClientTransport, S) -> Unit): TestResult

    /**
     * Every value crosses as it was written, both ways.
     */
    @Test
    public fun values(): TestResult = transports { client, server ->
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
            assertEquals(-1L, message.readLong())
            assertEquals(1.5f, message.readFloat())
            assertEquals(Double.MAX_VALUE, message.readDouble())
            assertEquals('é', message.readChar())
            assertEquals("Remex ✓", message.readString())
            assertContentEquals(byteArrayOf(-1, 0, 127), message.readByteArray())
            assertTrue(message.exhausted())
        }
    }

    /**
     * Messages arrive in order, and each connection only gets its own.
     */
    @Test
    public fun order(): TestResult = transports { client, server ->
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

    /**
     * A closed side ends the other once its earlier messages are read.
     */
    @Test
    public fun closing(): TestResult = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send { writeInt(1) }
        connection.close()

        assertEquals(1, served.receive().readInt())
        assertFailsWith<ConnectionClosedException> { served.receive() }
        assertFailsWith<ConnectionClosedException> { served.send { writeInt(2) } }
        assertFailsWith<ConnectionClosedException> { connection.send { writeInt(3) } }
    }

    /**
     * A closed server connection ends the client one once its earlier messages are read.
     */
    @Test
    public fun serverClosing(): TestResult = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        served.send { writeInt(1) }
        served.close()

        assertEquals(1, connection.receive().readInt())
        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    /**
     * Closing the server transport ends its connections.
     */
    @Test
    public fun transportClosing(): TestResult = transports { client, server ->
        val connection = client.connect()
        val _ = server.connections.first()

        server.close()

        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    /**
     * A closed server transport refuses new connections. A client transport told late closes the
     * connection it gave meanwhile.
     */
    @Test
    public fun closedTransport(): TestResult = transports { client, server ->
        server.close()

        val connection = try {
            client.connect()
        } catch (cause: CancellationException) {
            throw cause
        } catch (_: IllegalStateException) {
            return@transports
        }

        assertFailsWith<ConnectionClosedException> { connection.receive() }
    }

    /**
     * A message whose writer fails is not sent, and the connection goes on.
     */
    @Test
    public fun failedMessage(): TestResult = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        assertFailsWith<IllegalStateException> {
            connection.send {
                writeInt(1)
                error("The writer fails")
            }
        }

        connection.send { writeInt(2) }
        assertEquals(2, served.receive().readInt())
    }

    /**
     * A received message stays readable while the connection receives the next ones.
     */
    @Test
    public fun keptMessage(): TestResult = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()

        connection.send {
            writeString("first")
            writeInt(1)
        }

        connection.send { writeString("second") }

        val first = served.receive()
        val second = served.receive()

        assertEquals("second", second.readString())
        assertEquals("first", first.readString())
        assertEquals(1, first.readInt())
        assertTrue(first.exhausted())
    }

    /**
     * A value read past the end fails, so does one written late.
     */
    @Test
    public fun misuse(): TestResult = transports { client, server ->
        val connection = client.connect()
        val served = server.connections.first()
        var sink: Sink? = null

        connection.send {
            writeByte(1)
            sink = this
        }

        assertFailsWith<IllegalStateException> { sink?.writeInt(1) }

        val message = served.receive()

        assertEquals(1, message.readByte())
        assertFails { message.readByte() }
    }

    private fun Sink.writeAll() {
        writeBoolean(true)
        writeByte(Byte.MIN_VALUE)
        writeShort(Short.MAX_VALUE)
        writeInt(-42)
        writeLong(Long.MIN_VALUE)
        writeLong(Long.MAX_VALUE)
        writeLong(-1L)
        writeFloat(1.5f)
        writeDouble(Double.MAX_VALUE)
        writeChar('é')
        writeString("Remex ✓")
        writeByteArray(byteArrayOf(-1, 0, 127))
    }
}
