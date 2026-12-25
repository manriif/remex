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
package remex.tests.hook

import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.hook.dsl.Counts
import remex.tests.hook.dsl.Entries
import remex.tests.hook.dsl.Log
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HookTest {

    // A flow collected for long observes the changes the same session makes meanwhile, through
    // the same resource.
    @Test
    fun observeWhileUsing() = hooks { client ->
        val channel = client.open()

        val values = client.updates(channel)
            .onEach { value ->
                if (value == 0) {
                    client.send(channel, 1)
                    client.send(channel, 2)
                    client.send(channel, 3)
                }
            }
            .take(4)
            .toList()

        assertEquals(listOf(0, 1, 2, 3), values)

        client.send(channel, 4)
        channel.close()
    }

    // A flow on a namespace object, collected directly and by a program.
    @Test
    fun namespaceFlow() = hooks { client ->
        assertEquals(listOf(0, 2, 4), context(client) { Hub.counts(5, step = 2) }.toList())

        val summed by client.programs.creating(Int.adapter, Int.adapter) { limit ->
            var total by 0

            For(Hub.Counts(limit)) { _, value ->
                total += value
            }

            Return(total)
        }

        assertEquals(0 + 1 + 2 + 3, summed(4))
    }

    // A returned flow cannot keep a handle the program got before it, the handle never leaving
    // the server. Got inside the flow, the handle is read again at each collection.
    @Test
    fun returnedFlowOfHandle() = hooks { client ->
        val direct by client.programs.creating(Opened, Entries) { input ->
            Entries(input.Channel.Log.Entries())
        }

        val failure = assertFailsWith<Throwable> {
            direct(Opened(client.open())).values.toList()
        }

        assertTrue("inside the flow" in failure.message.orEmpty(), failure.message)

        val produced by client.programs.creating(Opened, Entries) { input ->
            Entries(
                Produce(Int.adapter) { collector ->
                    For(input.Channel.Log.Entries()) { _, entry ->
                        collector.Emit(entry)
                    }
                }
            )
        }

        assertEquals(listOf(1, 2, 3), produced(Opened(client.open())).values.toList())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun hooks(block: suspend (RemexClient<HookClientEnvironment>) -> Unit) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(HookServerEnvironment(), transport)
        val client = RemexClient(HookClientEnvironment(), transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
