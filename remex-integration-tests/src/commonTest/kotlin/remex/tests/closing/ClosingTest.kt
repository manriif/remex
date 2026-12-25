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
package remex.tests.closing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.server.ServerObserver
import remex.tests.TestTransport
import remex.tests.closing.dsl.Buffer
import remex.tests.closing.dsl.Pending
import remex.tests.closing.dsl.Size
import remex.tests.closing.dsl.Stream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ClosingTest {

    // A resource refusing to close when its program ends is closed by a later close of the session.
    @Test
    fun retried() = runTest {
        val service = ClosingServerService()
        val transport = TestTransport()
        val server = RemexServer.local(ClosingServerEnvironment { service }, transport)
        val client = RemexClient(ClosingClientEnvironment(), transport)

        try {
            val opened by client.programs.creating(Int.adapter, Int.adapter) { value ->
                Return(Buffer().Size() + value)
            }

            assertEquals(1, opened(1))
            assertFalse(service.buffers.single().closed)

            client.unbind()
            assertTrue(service.buffers.single().closed)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    // One still refusing when the session ends reaches the server, never silently.
    @Test
    fun reported() = runTest {
        val service = ClosingServerService()
        val transport = TestTransport()
        val reported = CompletableDeferred<Pair<Any, Throwable>>()

        val observer = object : ServerObserver<Unit> {

            override fun closeFailed(resource: Any, cause: Throwable) {
                val _ = reported.complete(resource to cause)
            }
        }

        val server = RemexServer.local(
            environment = ClosingServerEnvironment { service },
            transport = transport,
            observer = observer
        )

        val client = RemexClient(ClosingClientEnvironment(), transport)

        try {
            val opened by client.programs.creating(Int.adapter, Int.adapter) { value ->
                Return(Buffer().Size() + value)
            }

            assertEquals(1, opened(1))
        } finally {
            client.close()
        }

        val [resource, cause] = withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { reported.await() }
        }

        assertSame(service.buffers.single(), resource)
        assertEquals("The buffer is in use", cause.message)

        server.close()
        transport.close()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Suspending closes
    ///////////////////////////////////////////////////////////////////////////

    // The client that closes a stream waits until its close ended, and the session goes on
    // answering meanwhile.
    @Test
    fun suspendingClose() = closing { client, service ->
        service.gate = CompletableDeferred()

        val stream = client.stream(pending = 0)
        val closing = async { stream.close() }

        service.streams.single().closing.await()
        client.unbind()
        assertFalse(closing.isCompleted)

        val _ = service.gate.complete(Unit)
        closing.await()
        assertTrue(service.streams.single().closed.isCompleted)
    }

    // The stream that a program opens and does not return is closed before its result leaves.
    @Test
    fun suspendingEnd() = closing { client, service ->
        val pending by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Stream(value).Pending())
        }

        assertEquals(0, pending(0))
        assertTrue(service.streams.single().closed.isCompleted)
    }

    // A program closes a stream itself, once.
    @Test
    fun suspendingProgramClose() = closing { client, service ->
        val closed by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val stream by Stream(value)

            stream.Close()
            Return(value)
        }

        assertEquals(0, closed(0))
        assertTrue(service.streams.single().closed.isCompleted)
        assertEquals(1, service.streams.single().attempts)
    }

    // The streams that a client holds are closed when its connection ends.
    @Test
    fun suspendingSessionEnd() = closing { client, service ->
        val _ = client.stream(pending = 0)
        client.close()

        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { service.streams.single().closed.await() }
        }
    }

    // A server that closes cancels its sessions. The close of their streams still runs to its
    // end, and the server ends after it.
    @Test
    fun suspendingServerClose() = runTest {
        val service = ClosingServerService()
        val transport = TestTransport()
        val server = RemexServer.local(ClosingServerEnvironment { service }, transport)
        val client = RemexClient(ClosingClientEnvironment(), transport)

        try {
            val _ = client.stream(pending = 0)

            server.close()
            server.join()
            assertTrue(service.streams.single().closed.isCompleted)
        } finally {
            client.close()
            transport.close()
        }
    }

    // So does the close of the stream that a call leaves, when the call is cancelled meanwhile.
    @Test
    fun suspendingCancelledCall() = closing { client, service ->
        service.gate = CompletableDeferred()

        val pending by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Stream(value).Pending())
        }

        val call = async { runCatching { pending(0) } }
        val stream = service.opened.receive()

        stream.closing.await()
        call.cancelAndJoin()

        // The server reads the messages of a session in order, so it cancelled the call before
        // it answers this one.
        client.unbind()
        val _ = service.gate.complete(Unit)

        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { stream.closed.await() }
        }

        assertEquals(1, stream.attempts)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Failed closes
    ///////////////////////////////////////////////////////////////////////////

    // A close that fails goes to the client that asked for it, as the fault that the service
    // declares. A later close of the session tries the stream again.
    @Test
    fun failedClose() = closing { client, service ->
        val stream = client.stream(pending = 3)
        val failure = assertFailsWith<UnstoredException> { stream.close() }

        assertEquals(3, failure.bytes)
        assertFalse(service.streams.single().closed.isCompleted)

        client.unbind()
        client.stream(pending = 0).close()

        assertTrue(service.streams.first().closed.isCompleted)
        assertEquals(2, service.streams.first().attempts)
    }

    // So does the close that a program asks for. The end of the program tries again at once, then
    // the end of the next call does.
    @Test
    fun failedProgramClose() = closing { client, service ->
        val closed by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val stream by Stream(value)

            stream.Close()
            Return(value)
        }

        val failure = assertFailsWith<UnstoredException> { closed(3) }

        assertEquals(3, failure.bytes)
        assertEquals(2, service.streams.single().attempts)

        client.unbind()
        assertTrue(service.streams.single().closed.isCompleted)
    }

    // A resource that closes in place gives its failure too, here one that no service declares.
    @Test
    fun failedBlockingClose() = closing { client, service ->
        val buffer = client.buffer()
        val failure = assertFailsWith<IllegalStateException> { buffer.close() }

        assertEquals("The buffer is in use", failure.message)

        client.unbind()
        assertTrue(service.buffers.single().closed)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun closing(
        block: suspend TestScope.(
            client: RemexClient<ClosingClientEnvironment>,
            service: ClosingServerService
        ) -> Unit
    ) = runTest {
        val service = ClosingServerService()
        val transport = TestTransport()
        val server = RemexServer.local(ClosingServerEnvironment { service }, transport)
        val client = RemexClient(ClosingClientEnvironment(), transport)

        try {
            block(client, service)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
