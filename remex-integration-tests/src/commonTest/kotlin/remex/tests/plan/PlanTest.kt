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
package remex.tests.plan

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.invocable.await
import remex.server.RemexServer
import remex.server.ServerObserver
import remex.tests.TestTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.time.Duration

class PlanTest {

    // Each connection gets its own instance, which overrides the library service with what its
    // connection tells.
    @Test
    fun perConnection() = runTest {
        val transport = TestTransport()
        var connections = 0

        val server = RemexServer.local(
            PlanServerEnvironment { PaidPlanServerService(paid = connections++ > 0) },
            transport
        )

        val free = RemexClient(PlanClientEnvironment(), transport)
        val paid = RemexClient(PlanClientEnvironment(), transport)

        try {
            val refused = assertFailsWith<IllegalStateException> { free.open("data") }

            assertEquals("Opening data needs a paid plan", refused.message)
            assertEquals("data", paid.open("data"))
        } finally {
            free.close()
            paid.close()
            server.close()
            transport.close()
        }
    }

    // The observer of the server sees the session and the invocation the call of the client
    // shows.
    @Test
    fun observed() = runTest {
        val events = Channel<String>(Channel.UNLIMITED)
        val transport = TestTransport()

        val observer = object : ServerObserver<Unit> {

            override fun opened(metadata: Unit, session: Long) {
                val _ = events.trySend("opened $session")
            }

            override fun invoked(metadata: Unit, session: Long, invocation: Long) {
                val _ = events.trySend("invoked $session $invocation")
            }

            override fun completed(
                metadata: Unit,
                session: Long,
                invocation: Long,
                duration: Duration,
                cause: Throwable?
            ) {
                val _ = events.trySend("completed $session $invocation ${cause?.message}")
            }
        }

        val server = RemexServer.local(PlanServerEnvironment(), transport, observer = observer)
        val client = RemexClient(PlanClientEnvironment(), transport)

        try {
            val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
                Return(value * Literal(2))
            }

            val call = doubled.call(3)

            assertEquals(6, call.await())

            val [session, invocation] = assertNotNull(call.id)

            assertEquals("opened $session", events.receive())
            assertEquals("invoked $session $invocation", events.receive())
            assertEquals("completed $session $invocation null", events.receive())
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
