@file:OptIn(RemexTransportApi::class)

package remex.transport.worker

import kotlinx.coroutines.test.runTest
import remex.transport.RemexTransportApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// A real worker, started from a script of the test resources that stands for its server: it
// accepts each connection and sends back what it receives. Only a browser has workers, so the
// tests do nothing in Node.js.
class WorkerScriptTest {

    @Test
    fun classic() = echo(module = false)

    @Test
    fun module() = echo(module = true)

    // A worker whose script does not load fails, which closes the transport.
    @Test
    fun missing() = worker("kotlin/missing-worker.js") { transport ->
        assertFailsWith<IllegalStateException> { transport.connect() }
    }

    // The values cross to the thread of the worker and back, the bytes beside the text.
    private fun echo(module: Boolean) = worker("kotlin/echo-worker.js", module) { transport ->
        val connection = transport.connect()
        val bytes = ByteArray(70_000) { it.toByte() }

        connection.send {
            writeString("text")
            writeInt(7)
            writeByteArray(bytes)
        }

        val message = connection.receive()

        assertEquals("text", message.readString())
        assertEquals(7, message.readInt())
        assertContentEquals(bytes, message.readByteArray())
        assertTrue(message.exhausted())
    }

    // The test resources of the module are served at kotlin/, from the page of the tests.
    private fun worker(
        url: String,
        module: Boolean = false,
        block: suspend (WorkerClientTransport) -> Unit
    ) = runTest {
        if (!hasWorkers()) {
            return@runTest
        }

        val transport = WorkerClientTransport(url, module)

        try {
            block(transport)
        } finally {
            transport.close()
        }
    }
}

private fun hasWorkers(): Boolean = js("typeof Worker !== 'undefined'")
