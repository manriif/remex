package shuttle.tests.split

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.server.ServerEnvironmentFactory
import shuttle.server.ShuttleServer
import shuttle.tests.TestTransport
import shuttle.tests.split.dsl.Account
import shuttle.tests.split.dsl.Add
import shuttle.tests.split.dsl.Balance
import shuttle.tests.split.dsl.Open
import shuttle.tests.split.dsl.Snapshot
import shuttle.tests.split.dsl.ThreadName
import shuttle.tests.split.dsl.Total
import shuttle.transport.Connection
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SplitTest {

    // A server service delegating its markers works like one implementing them in place.
    @Test
    fun delegated() = split(SplitServerEnvironment { SplitServerService() }) { client ->
        val balance by client.programs.creating(Int.adapter, Int.adapter) { amount ->
            val ledger by Open()
            ledger.Add(amount)
            ledger.Add(amount)

            val snapshot by ledger.Snapshot()
            Return(snapshot.account.Balance() + ledger.Account().Balance() + ledger.Total())
        }

        assertEquals(3 * 10, balance(5))
    }

    // A delegate's blocking member runs off the program thread, the others stay on it.
    @Test
    fun delegateBlocking() = split(SplitServerEnvironment { SplitServerService() }) { client ->
        val threads by client.programs.creating(Int.adapter, String.adapter) { _ ->
            val ledger by Open()
            Return(ledger.ThreadName() + "|" + ledger.Account().ThreadName())
        }

        val (ledger, account) = threads(0).split("|")

        assertTrue(ledger.isBlocking, ledger)
        assertFalse(account.isBlocking, account)
    }

    // A blocking server service makes its delegated members blocking.
    @Test
    fun serviceBlocking() = split(
        BlockingSplitServerEnvironment { BlockingSplitServerService() }
    ) { client ->
        val thread by client.programs.creating(Int.adapter, String.adapter) { _ ->
            Return(Open().Account().ThreadName())
        }

        assertTrue(thread(0).isBlocking)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun split(
        environment: ServerEnvironmentFactory<Connection>,
        block: suspend (ShuttleClient<SplitClientEnvironment>) -> Unit
    ) = runTest {
        val executor = Executors.newSingleThreadExecutor { Thread(it, BLOCKING_THREAD) }
        val dispatcher = executor.asCoroutineDispatcher()
        val transport = TestTransport()
        val server = ShuttleServer.local(environment, transport, blockingDispatcher = dispatcher)
        val client = ShuttleClient(SplitClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
            dispatcher.close()
        }
    }

    private val String.isBlocking: Boolean
        get() = startsWith(BLOCKING_THREAD)

    private companion object {

        const val BLOCKING_THREAD = "blocking"
    }
}
