package remex.tests.split

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.ServerEnvironmentFactory
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.blocking.blockingDispatcher
import remex.tests.blocking.isBlocking
import remex.tests.split.dsl.Account
import remex.tests.split.dsl.Add
import remex.tests.split.dsl.Balance
import remex.tests.split.dsl.Open
import remex.tests.split.dsl.Snapshot
import remex.tests.split.dsl.ThreadName
import remex.tests.split.dsl.Total
import remex.transport.Connection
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
        block: suspend (RemexClient<SplitClientEnvironment>) -> Unit
    ) = runTest {
        val dispatcher = blockingDispatcher()
        val transport = TestTransport()
        val server = RemexServer.local(environment, transport, blockingDispatcher = dispatcher)
        val client = RemexClient(SplitClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
            dispatcher.close()
        }
    }
}
