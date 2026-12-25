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
