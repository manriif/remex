package shuttle.tests.plan

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.invocable.await
import shuttle.server.ServerObserver
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.transport.Connection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration

class PlanTest {

    // Each connection gets its own instance, which overrides the library service with what its
    // connection tells.
    @Test
    fun perConnection() = runTest {
        val transport = TestTransport()
        var connections = 0

        val server = ShuttleServer.local(
            PlanServerEnvironment { PaidPlanServerService(paid = connections++ > 0) },
            transport
        )

        val free = ShuttleClient(PlanClientEnvironment(), transport)
        val paid = ShuttleClient(PlanClientEnvironment(), transport)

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

        val observer = object : ServerObserver<Connection> {

            override fun opened(connection: Connection, session: Long) {
                val _ = events.trySend("opened $session")
            }

            override fun invoked(connection: Connection, session: Long, invocation: Long) {
                val _ = events.trySend("invoked $session $invocation")
            }

            override fun completed(
                connection: Connection,
                session: Long,
                invocation: Long,
                duration: Duration,
                cause: Throwable?
            ) {
                val _ = events.trySend("completed $session $invocation ${cause?.message}")
            }
        }

        val server = ShuttleServer.local(PlanServerEnvironment(), transport, observer = observer)
        val client = ShuttleClient(PlanClientEnvironment(), transport)

        try {
            val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
                Return(value * Literal(2))
            }

            val call = doubled.call(3)

            assertEquals(6, call.await())

            val session = call.session
            val invocation = call.invocation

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
