package shuttle.transport.worker

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import shuttle.transport.ConnectionClosedException
import shuttle.transport.Sink
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// A message channel stands for the worker: the page posts to one port, the worker listens on the
// other, like on its global scope.
class WorkerTransportTest {

    // Every value crosses as it was written, both ways.
    @Test
    fun values() = transports { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        page.send { writeAll() }
        worker.send { writeAll() }

        listOf(worker, page).forEach { connection ->
            val message = connection.receive()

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
        val page = client.connect()
        val worker = server.connections.first()

        page.send { writeInt(1) }
        page.close()

        assertEquals(1, worker.receive().readInt())
        assertFailsWith<ConnectionClosedException> { worker.receive() }
        assertFailsWith<ConnectionClosedException> { worker.send { writeInt(2) } }
        assertFailsWith<ConnectionClosedException> { page.send { writeInt(3) } }
    }

    // Closing the server ends its connections.
    @Test
    fun serverClosing() = transports { client, server ->
        val page = client.connect()
        val _ = server.connections.first()

        server.close()

        assertFailsWith<ConnectionClosedException> { page.receive() }
    }

    // Closing the page, as a failing worker does, ends its connections and refuses new ones.
    @Test
    fun clientClosing() = transports { client, server ->
        val page = client.connect()
        val worker = server.connections.first()

        client.close()

        assertFailsWith<ConnectionClosedException> { page.receive() }
        assertFailsWith<ConnectionClosedException> { worker.receive() }
        assertFailsWith<IllegalStateException> { client.connect() }
    }

    // A value read as another type fails, so does a value read past the end, or written late.
    @Test
    fun misuse() = transports { client, server ->
        val page = client.connect()
        val worker = server.connections.first()
        var sink: Sink? = null

        page.send {
            writeString("text")
            sink = this
        }

        assertFailsWith<IllegalStateException> { sink?.writeInt(1) }

        val message = worker.receive()

        assertFailsWith<IllegalStateException> { message.readInt() }
        assertFailsWith<IllegalStateException> { message.readString() }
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
        writeString("Shuttle ✓")
        writeByteArray(byteArrayOf(-1, 0, 127))
    }

    private fun transports(
        block: suspend (WorkerClientTransportImpl, WorkerServerTransportImpl) -> Unit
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
