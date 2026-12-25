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
package remex.tests.wire

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.ProgramAbortedException
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.adapter.flow
import remex.server.RemexServer
import remex.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

// The messages that docs/advanced/wire-format.md shows, as a client really sends and reads them.
// A change of a layout or of a message fails here, which tells to correct the document with it.
class WireTest {

    @Test
    fun builtins() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 2 | Int 3"
        ),
        received = listOf(
            "Executed | Long 0 | Int 5"
        )
    ) { client ->
        assertEquals(5, client.add(2, 3))
    }

    @Test
    fun nullables() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Boolean true | Boolean true | Boolean true | " +
                "Int 1 | Boolean true | Int 2",
            "Invoke | Long 1 | Short -32768 | Boolean false | Boolean false | Boolean false"
        ),
        received = listOf(
            "Executed | Long 0 | Boolean true | String \"1,2\"",
            "Executed | Long 1 | Boolean false"
        )
    ) { client ->
        assertEquals("1,2", client.label(Point(1, 2)))
        assertEquals(null, client.label(null))
    }

    @Test
    fun optionalModels() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Boolean true | Boolean true | Boolean true | " +
                "Int 1 | Boolean true | Int 2",
            "Invoke | Long 1 | Short -32768 | Boolean false | Boolean false | Boolean false"
        ),
        received = listOf(
            "Executed | Long 0 | Boolean true | Int 1 | Int 2",
            "Executed | Long 1 | Boolean false"
        )
    ) { client ->
        assertEquals(2, client.mirror(Point(1, 2))?.y)
        assertEquals(null, client.mirror(null))
    }

    @Test
    fun models() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | String \"door\" | Boolean false | " +
                "Boolean false | Boolean false | Int 2 | Int 1 | Int 2 | Int 3 | Int 4"
        ),
        received = listOf(
            "Executed | Long 0 | Int 2 | Int 1 | Int 2 | Int 3 | Int 4"
        )
    ) { client ->
        val shape = Shape("door", origin = null, corners = listOf(Point(1, 2), Point(3, 4)))
        assertEquals(2, client.outline(shape).size)
    }

    @Test
    fun maps() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 2 | String \"a\" | Int 1 | String \"b\" | Int 2"
        ),
        received = listOf(
            "Executed | Long 0 | Int 2 | Int 1 | Int 2"
        )
    ) { client ->
        assertEquals(setOf(1, 2), client.sizes(mapOf("a" to 1, "b" to 2)))
    }

    @Test
    fun cases() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Short 1 | Int 7 | Int 1",
            "Invoke | Long 1 | Short -32768 | Short 0 | Int 0"
        ),
        received = listOf(
            "Executed | Long 0 | Short 2 | Int 2 | Int 1 | Int 2",
            "Executed | Long 1 | Short 0"
        )
    ) { client ->
        val _ = client.repaint(Paint.Solid(7), Level.High)
        val _ = client.repaint(Paint.None, Level.Low)
    }

    @Test
    fun composites() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Long 1 | Int 500000000"
        ),
        received = listOf(
            "Executed | Long 0 | Long 3 | Int 0"
        )
    ) { client ->
        assertEquals(3_000.milliseconds, client.stretch(1_500.milliseconds))
    }

    @Test
    fun generics() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | String \"x\"",
            "Install | Short -32767",
            "Invoke | Long 1 | Short -32767 | Int 1 | Int 2"
        ),
        received = listOf(
            "Executed | Long 0 | String \"x\" | String \"x\"",
            "Executed | Long 1 | Int 1 | Int 2 | Int 1 | Int 2"
        )
    ) { client ->
        assertEquals("x" to "x", client.twice(String.adapter, "x"))
        assertEquals(1, client.twice(Point, Point(1, 2)).second.x)
    }

    @Test
    fun resources() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | String \"board\"",
            "Install | Short -32767",
            "Invoke | Long 1 | Short -32767 | Long 0",
            "Release | Long 2 | Long 0"
        ),
        received = listOf(
            "Executed | Long 0 | Long 0",
            "Executed | Long 1 | Int 5",
            "Released | Long 2"
        )
    ) { client ->
        val canvas = client.open("board")

        assertEquals(5, client.width(canvas))
        canvas.close()
    }

    @Test
    fun returnedFlow() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 64 | Int 1"
        ),
        received = listOf(
            "CollectorEmit | Long 0 | Short 0 | Int 1 | Int 3 | Int 4",
            "Executed | Long 0"
        )
    ) { client ->
        assertEquals(4, client.points(1).toList().single().y)
    }

    @Test
    fun givenFlow() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768",
            "StreamElements | Long 0 | Long 0 | Int 1 | Int 7 | Byte 1"
        ),
        received = listOf(
            "StreamOpen | Long 0 | Long 0 | Short 0 | Int 64 | Boolean false",
            "StreamClose | Long 0 | Long 0",
            "Executed | Long 0 | Int 7"
        )
    ) { client ->
        assertEquals(7, client.total(flowOf(7)))
    }

    @Test
    fun collector() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 0 | Int 1",
            "CollectorAck | Long 0 | Short 0 | Int 1 | Boolean false"
        ),
        received = listOf(
            "CollectorEmit | Long 0 | Short 0 | Int 1 | Int 0",
            "Executed | Long 0"
        )
    ) { client ->
        val taken = mutableListOf<Int>()

        client.countTo(1) { taken += it }
        assertEquals(listOf(0), taken)
    }

    @Test
    fun callback() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | String \"size\"",
            "CallbackReply | Long 0 | Long 0 | Boolean true | Int 4"
        ),
        received = listOf(
            "CallbackCall | Long 0 | Short 0 | Long 0 | String \"size\"",
            "Executed | Long 0 | Int 5"
        )
    ) { client ->
        assertEquals(5, client.ask("size") { it.length })
    }

    @Test
    fun echo() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 4"
        ),
        received = listOf(
            "Echo | Long 0 | String \"doubling\"",
            "Executed | Long 0 | Int 8"
        )
    ) { client ->
        val doubled by client.programs.creating(Int.adapter, Int.adapter) { value ->
            Echo("doubling")
            value * Literal(2)
        }

        assertEquals(8, doubled(4))
    }

    @Test
    fun abort() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 3",
            "Cancel | Long 0"
        ),
        received = listOf(
            "Aborted | Long 0 | Int 3"
        )
    ) { client ->
        val stopped by client.programs.creating(Int.adapter, Int.adapter) { code ->
            Abort(code)
        }

        assertEquals(3, assertFailsWith<ProgramAbortedException> { stopped(3) }.exitCode)
    }

    @Test
    fun programFlow() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | Int 5",
            "Collect | Long 1 | Short -32768 | Int 1 | Int 0 | Int 1 | Short 0 | " +
                "Boolean true | Byte 3 | Int 5 | Boolean false | Boolean false | Boolean false | " +
                "Int 1 | Int 1 | Byte 0 | Boolean false | Byte 3 | Int 0 | Short 0 | Int 64"
        ),
        received = listOf(
            "Executed | Long 0 | Boolean true | Int 1 | Int 0 | Int 1 | Short 0 | " +
                "Boolean true | Byte 3 | Int 5 | Boolean false | Boolean false | Boolean false",
            "CollectorEmit | Long 1 | Short -1 | Int 1 | Int 5",
            "Executed | Long 1"
        )
    ) { client ->
        val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
            Produce(Int.adapter) { it.Emit(count) }
        }

        assertEquals(listOf(5), counted(5).toList())
    }

    @Test
    fun fault() = wire(
        sent = listOf(
            "Install | Short -32768",
            "Invoke | Long 0 | Short -32768 | String \"door\"",
            "Cancel | Long 0"
        ),
        received = listOf(
            "Failed | Long 0 | Int 1 | Int 1 | Short 1 | Short 0 | Boolean true | Byte 8 | " +
                "String \"door\" | Boolean false"
        )
    ) { client ->
        val failure = assertFailsWith<ShapeMissingException> { client.find("door") }
        assertEquals("door", failure.name)
    }

    private fun wire(
        sent: List<String>,
        received: List<String>,
        block: suspend (RemexClient<WireClientEnvironment>) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val recorder = WireRecorder(transport)
        val server = RemexServer.local(WireServerEnvironment(), transport)
        val client = RemexClient(WireClientEnvironment(), recorder)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }

        assertEquals(sent to received, recorder.sent to recorder.received)
    }
}
