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
package remex.tests

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.count
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.client.stdlib.dsl.Repeat
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.generic.Box
import remex.tests.generic.GenericClientEnvironment
import remex.tests.generic.GenericServerEnvironment
import remex.tests.generic.echo
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SESSIONS = 100
private const val CALLS = 20
private const val LARGE = 100_000
private const val PROGRAMS = 65_536

// A remote server under load, with its default limits, which a usual program stays within.
class StressTest {

    // Many sessions at once, each calling over and over.
    @Test
    fun sessions() = served { transport ->
        coroutineScope {
            repeat(SESSIONS) { index ->
                launch {
                    val client = RemexClient(RoundTripClientEnvironment(), transport)

                    val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
                        Return(value * Literal(2))
                    }

                    try {
                        repeat(CALLS) { assertEquals(index * 2, doubled(index)) }
                    } finally {
                        client.close()
                    }
                }
            }
        }
    }

    // A large collection built by a program, and a long flow sent to the client.
    @Test
    fun largeCollections() = served { transport ->
        val client = RemexClient(RoundTripClientEnvironment(), transport)

        val built by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val numbers by MutableListOf(Int.adapter)

            Repeat(count) { numbers.Add(it) }
            Return(numbers.Size)
        }

        val ticks by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { collector ->
                Repeat(count) { collector.Emit(it) }
            }
        }

        try {
            assertEquals(LARGE, built(LARGE))
            assertEquals(LARGE, ticks(LARGE).count())
        } finally {
            client.close()
        }
    }

    // A generic function called directly keeps one program for each set of type arguments, even
    // when each call builds the adapter of its type argument. A client has 65,536 program
    // identifiers, which a program per call would use up.
    @Test
    fun genericCalls() = served(GenericServerEnvironment()) { transport ->
        val client = RemexClient(GenericClientEnvironment(), transport)

        try {
            repeat(PROGRAMS + 1) { index ->
                assertEquals(index, client.echo(Box.Adapter(Int.adapter), Box(index)).value)
            }
        } finally {
            client.close()
        }
    }

    private fun served(
        environment: ServerEnvironmentDefinition<Unit> = RoundTripServerEnvironment(),
        block: suspend (TestTransport) -> Unit
    ) = runBlocking(Dispatchers.Default) {
        val transport = TestTransport()
        val server = RemexServer.remote(environment, transport)

        try {
            block(transport)
        } finally {
            server.close()
            transport.close()
        }
    }
}
