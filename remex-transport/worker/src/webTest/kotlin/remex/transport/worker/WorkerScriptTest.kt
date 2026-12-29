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

import koworker.InternalKoworkerApi
import koworker.WorkerScript
import kotlinx.coroutines.test.runTest
import remex.transport.RemexTransportApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// The test resources of the module are served at kotlin/, from the page of the tests.
private const val ECHO = "kotlin/echo-worker.js"

// The script then fails unless the page names its worker echo-1.
private const val NAMED = "$ECHO?name=echo-1"

// Scripts as Koworker generates them, the second one under another name than the script wants.
@OptIn(InternalKoworkerApi::class)
private val Script = WorkerScript(name = "echo-1", address = NAMED)

@OptIn(InternalKoworkerApi::class)
private val OtherScript = WorkerScript(name = "echo-2", address = NAMED)

// A real worker, started from a script of the test resources that stands for its server: it
// accepts each connection and sends back what it receives. Only a browser has workers, so the
// tests do nothing in Node.js.
class WorkerScriptTest {

    @Test
    fun classic() = worker({ WorkerClientTransport(ECHO) }, ::echo)

    @Test
    fun module() = worker({ WorkerClientTransport(ECHO, module = true) }, ::echo)

    // The name reaches the worker, whose script fails under another one.
    @Test
    fun named() = worker({ WorkerClientTransport(NAMED, name = "echo-1") }, ::echo)

    // A script of Koworker starts as a module, under its own name unless the page gives another.
    @Test
    fun script() = worker({ WorkerClientTransport(Script) }, ::echo)

    @Test
    fun renamed() = worker({ WorkerClientTransport(OtherScript, name = "echo-1") }, ::echo)

    // A worker whose script does not load fails, which closes the transport.
    @Test
    fun missing() = worker({ WorkerClientTransport("kotlin/missing-worker.js") }, ::refused)

    // The values cross to the thread of the worker and back, the bytes beside the text.
    private suspend fun echo(transport: WorkerClientTransport) {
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

    // The worker failed, so its transport is closed.
    private suspend fun refused(transport: WorkerClientTransport) {
        assertFailsWith<IllegalStateException> { transport.connect() }
    }

    private fun worker(
        start: () -> WorkerClientTransport,
        block: suspend (WorkerClientTransport) -> Unit
    ) = runTest {
        if (!hasWorkers()) {
            return@runTest
        }

        val transport = start()

        try {
            block(transport)
        } finally {
            transport.close()
        }
    }
}

private fun hasWorkers(): Boolean = js("typeof Worker !== 'undefined'")
