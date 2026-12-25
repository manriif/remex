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
package remex.tests.split

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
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
            Return(snapshot.Account.Balance() + ledger.Account().Balance() + ledger.Total())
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

        val [ledger, account] = threads(0).split("|")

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
        environment: ServerEnvironmentDefinition<Unit>,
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
