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

package remex.tests.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.server.RemexServer
import remex.server.ServerObserver
import remex.tests.TestTransport
import remex.tests.session.dsl.Count
import remex.tests.session.dsl.Hold
import remex.tests.session.dsl.Lease
import remex.transport.ClientConnection
import remex.transport.ClientTransport
import remex.transport.ConnectionClosedException
import remex.transport.RemexTransportApi
import remex.transport.Source
import kotlin.concurrent.Volatile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SessionTest {

    // A lost connection fails the invocations it carried, and the server ends their programs and
    // closes what they held. The next invocation opens a new session.
    @Test
    fun lostConnection() = session { client, service, connections ->
        val held by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Return(Hold(Lease()) + value)
        }

        val call = async { runCatching { held(1) } }

        service.held.await()
        connections.drop()

        assertIs<ConnectionClosedException>(call.await().exceptionOrNull())
        service.leases.single().closed.await()
        assertEquals(2, client.echo(2))
    }

    // A client stopping a stream early ends its producer on the server, which closes what the
    // producer held.
    @Test
    fun stoppedStream() = session { client, service, _ ->
        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { start ->
            Produce(Int.adapter) { collector ->
                Count(Lease(), start, collector)
            }
        }

        assertEquals(5, counted(5).first())
        service.leases.single().closed.await()
    }

    // A caller that leaves while the reply travels never takes the resource that the reply
    // returns, so the server closes it. A resource that the client holds already stays open.
    @Test
    fun abandonedReply() = session { client, service, connections ->
        // Installs both functions, so that only their replies travel below.
        client.lease().close()
        val shared = client.shared()

        suspend fun abandon(call: suspend () -> Any) {
            val held = connections.hold()
            val leaving = async { runCatching { call() } }

            held.arrived()
            leaving.cancelAndJoin()
            held.release()

            // The server reads the messages of a session in order, so it handled the cancellation
            // before it answers this call.
            assertEquals(1, client.echo(1))
        }

        abandon { client.lease() }
        assertTrue(service.leases.last().closed.isCompleted)

        abandon { client.shared() }
        assertFalse(service.common.closed.isCompleted)

        shared.close()
        assertTrue(service.common.closed.isCompleted)
    }

    // A handle of a connection that ended fails like a call on that connection.
    @Test
    fun deadHandle() = session { client, service, connections ->
        val lease = client.lease()
        val waiting = async { runCatching { client.hold(lease) } }

        service.held.await()
        connections.drop()
        assertIs<ConnectionClosedException>(waiting.await().exceptionOrNull())

        // The next call connects again, and the handle belongs to the connection that ended.
        val dead = assertFailsWith<ConnectionClosedException> { client.hold(lease) }
        assertTrue("resource" in dead.message.orEmpty())

        // Closing it fails the same way, since nothing tells how the server closed the lease.
        val closed = assertFailsWith<ConnectionClosedException> { lease.close() }
        assertTrue("resource" in closed.message.orEmpty())
    }

    // The handle of a client that closed is dead too.
    @Test
    fun closedClient() = session { client, _, _ ->
        val lease = client.lease()
        client.close()

        val dead = assertFailsWith<ConnectionClosedException> { lease.close() }
        assertTrue("resource" in dead.message.orEmpty())
    }

    // A close whose answer is lost with the connection fails like a call in progress. The server
    // closed the lease, but the client never learned it.
    @Test
    fun lostClose() = session { client, service, connections ->
        val lease = client.lease()
        val held = connections.hold()
        val closing = async { runCatching { lease.close() } }

        held.arrived()
        connections.drop()

        assertIs<ConnectionClosedException>(closing.await().exceptionOrNull())
        assertTrue(service.leases.single().closed.isCompleted)
    }

    // A client breaking the protocol ends its session, and the server owner learns why.
    @Test
    fun brokenProtocol() = runTest {
        val failure = CompletableDeferred<Throwable>()
        val transport = TestTransport()

        val observer = object : ServerObserver<Unit> {

            override fun closed(metadata: Unit, session: Long?, cause: Throwable?) {
                if (cause != null) {
                    val _ = failure.complete(cause)
                }
            }
        }

        val server = RemexServer.local(
            environment = SessionServerEnvironment { SessionServerService() },
            transport = transport,
            observer = observer
        )

        val connection = transport.connect()

        try {
            // The handshake starts with the protocol version, which an empty message lacks.
            connection.send {}
            assertNotNull(failure.await().message)
        } finally {
            connection.close()
            server.close()
            transport.close()
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun session(
        block: suspend TestScope.(
            client: RemexClient<SessionClientEnvironment>,
            service: SessionServerService,
            connections: ControlledTransport
        ) -> Unit
    ) = runTest {
        val service = SessionServerService()
        val transport = TestTransport()
        val connections = ControlledTransport(transport)
        val server = RemexServer.local(SessionServerEnvironment { service }, transport)
        val client = RemexClient(SessionClientEnvironment(), connections)

        try {
            block(client, service, connections)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }

    // Connects through another transport. On demand, it drops the connections that it made, or
    // holds what the server sends them.
    private class ControlledTransport(private val transport: ClientTransport) : ClientTransport {

        private val connections = mutableListOf<ClientConnection>()

        @Volatile
        private var held: Held? = null

        override suspend fun connect(): ClientConnection {
            val connection = transport.connect()
            connections += connection

            return object : ClientConnection by connection {

                override suspend fun receive(): Source {
                    val message = connection.receive()

                    held?.wait()
                    return message
                }
            }
        }

        // A message that is held is lost with its connection, like one still on its way.
        fun drop() {
            connections.forEach(ClientConnection::close)
            held?.lose()
        }

        // Holds every message of the server from now on, until it is released.
        fun hold(): Held = Held().also { held = it }

        inner class Held {

            private val waiting = CompletableDeferred<Unit>()
            private val released = CompletableDeferred<Unit>()

            suspend fun wait() {
                val _ = waiting.complete(Unit)
                released.await()
            }

            // Suspends until a message of the server waits.
            suspend fun arrived() = waiting.await()

            fun release() {
                held = null
                val _ = released.complete(Unit)
            }

            fun lose() {
                held = null
                val _ = released.completeExceptionally(ConnectionClosedException())
            }
        }
    }
}
