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

package remex.transport.worker

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import remex.transport.ClientTransport
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.conformance.TransportConformance
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// A message channel stands for the worker: the page posts to one port, the worker listens on the
// other, like on its global scope.
class WorkerTransportTest : TransportConformance<WorkerServerTransport>() {

    override fun transports(block: suspend (ClientTransport, WorkerServerTransport) -> Unit) =
        worker(block)

    // Closing the page, as a failing worker does, ends its connections and refuses new ones.
    @Test
    fun clientClosing() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        client.close()

        assertFailsWith<ConnectionClosedException> { page.receive() }
        assertFailsWith<ConnectionClosedException> { worker.receive() }
        assertFailsWith<IllegalStateException> { client.connect() }
    }

    // A value read as another type fails.
    @Test
    fun mismatch() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        page.send { writeString("text") }

        val message = worker.receive()

        assertFailsWith<IllegalStateException> { message.readInt() }
        assertFailsWith<IllegalStateException> { message.readString() }
    }

    // The text of a message carries every character as it is, a string and a byte array of any
    // size, and the numbers at their limits.
    @Test
    fun text() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()
        val long = "long \uD83D\uDE00 ".repeat(40)
        val bytes = ByteArray(70_000) { it.toByte() }

        page.send {
            writeString("")
            writeString("\uD83D\uDE00 \uD800 \uFFFF")
            writeString(long)
            writeByteArray(ByteArray(0))
            writeByteArray(bytes)
            writeInt(Int.MIN_VALUE)
            writeInt(Int.MAX_VALUE)
            writeShort(Short.MIN_VALUE)
            writeChar('\uFFFF')
            writeFloat(Float.MIN_VALUE)
            writeDouble(-0.0)
            writeDouble(Double.NaN)
            writeDouble(Double.MIN_VALUE)
        }

        val message = worker.receive()

        assertEquals("", message.readString())
        assertEquals("\uD83D\uDE00 \uD800 \uFFFF", message.readString())
        assertEquals(long, message.readString())
        assertContentEquals(ByteArray(0), message.readByteArray())
        assertContentEquals(bytes, message.readByteArray())
        assertEquals(Int.MIN_VALUE, message.readInt())
        assertEquals(Int.MAX_VALUE, message.readInt())
        assertEquals(Short.MIN_VALUE, message.readShort())
        assertEquals('\uFFFF', message.readChar())
        assertEquals(Float.MIN_VALUE.toRawBits(), message.readFloat().toRawBits())
        assertEquals((-0.0).toRawBits(), message.readDouble().toRawBits())
        assertTrue(message.readDouble().isNaN())
        assertEquals(Double.MIN_VALUE, message.readDouble())
        assertTrue(message.exhausted())
    }

    // The messages sent in one turn of the event loop leave together and arrive apart, in order.
    @Test
    fun batch() = worker { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        repeat(3) { index -> page.send { writeInt(index) } }
        worker.send { writeString("reply") }

        repeat(3) { index ->
            val message = worker.receive()

            assertEquals(index, message.readInt())
            assertTrue(message.exhausted())
        }

        assertEquals("reply", page.receive().readString())
    }

    @Suppress("RemoveExplicitTypeArguments")
    private fun worker(
        block: suspend (WorkerClientTransportImpl, WorkerServerTransport) -> Unit
    ) = runTest {
        val channel = MessageChannel()
        val server = WorkerServerTransportImpl(channel.port2.unsafeCast<Endpoint>())

        val client = WorkerClientTransportImpl(channel.port1.unsafeCast<Endpoint>()) {
            channel.port1.close()
        }

        // Ports listened to with addEventListener deliver once started.
        channel.port1.start()
        channel.port2.start()

        try {
            block(client, server)
        } finally {
            client.close()
            server.close()
            channel.port2.close()
        }
    }
}
