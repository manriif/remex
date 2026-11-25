package remex.tests.closing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.ServerObserver
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.closing.dsl.Buffer
import remex.tests.closing.dsl.Size
import remex.transport.Connection
import kotlin.test.Test
import kotlin.test.assertEquals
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
        val reported = CompletableDeferred<Pair<AutoCloseable, Throwable>>()

        val observer = object : ServerObserver<Connection> {

            override fun closeFailed(resource: AutoCloseable, cause: Throwable) {
                val _ = reported.complete(resource to cause)
            }
        }

        val server = RemexServer.local(
            factory = ClosingServerEnvironment { service },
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

        val (resource, cause) = withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { reported.await() }
        }

        assertSame(service.buffers.single(), resource)
        assertEquals("The buffer is in use", cause.message)

        server.close()
        transport.close()
    }
}
