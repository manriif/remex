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
package remex.tests.inheritance

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.inheritance.dsl.Describe
import remex.tests.inheritance.dsl.Disk
import remex.tests.inheritance.dsl.Limit
import remex.tests.inheritance.dsl.Peek
import remex.tests.inheritance.dsl.Position
import remex.tests.inheritance.dsl.Read
import remex.tests.inheritance.dsl.Reel
import remex.tests.inheritance.dsl.Seek
import remex.tests.inheritance.dsl.Skip
import remex.tests.inheritance.dsl.Tape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A resource inherits the members of the handle markers that it extends, in direct calls and in
// programs.
class InheritanceTest {

    // The resource is the receiver, alone or before the other arguments.
    @Test
    fun direct() = inheritance { client ->
        val disk = client.disk(4)

        assertEquals(4, client.read(disk))
        assertEquals(3, client.skip(disk, 3))
        assertEquals(3, client.position(disk))

        client.setLimit(disk, 5)

        assertEquals(5, client.limit(disk))
        assertEquals(1, client.skip(disk, 3, wrap = true))

        client.seek(disk, 2)

        assertEquals(2, client.position(disk))
    }

    // A flow and a generic function are inherited like any other member.
    @Test
    fun flowAndGeneric() = inheritance { client ->
        val disk = client.disk(3)

        assertEquals(listOf(0, 1, 2), client.values(disk).toList())
        assertEquals(3 to "three", client.tagged(String.adapter, disk, "three"))
    }

    // The member that the resource declares itself wins, then the one of the nearest marker.
    @Test
    fun overrides() = inheritance { client ->
        val tape = client.tape(4)
        val disk = client.disk(4)

        assertEquals(40, client.read(tape))
        assertEquals("source 4", client.describe(tape))
        assertEquals("seekable 4", client.describe(disk))
    }

    // Each resource has its own members, and the inherited ones act on it alone.
    @Test
    fun separateResources() = inheritance { client ->
        val first = client.disk(1)
        val second = client.disk(2)

        client.seek(first, 7)

        assertEquals(7, client.position(first))
        assertEquals(0, client.position(second))
    }

    // An inherited member fails on a closed resource, like a member of the resource itself.
    @Test
    fun closed() = inheritance { client ->
        val disk = client.disk(4)

        disk.close()

        assertFailsWith<IllegalStateException> { client.read(disk) }
    }

    // Programs call the same members, the program-only ones included.
    @Test
    fun programs() = inheritance { client ->
        val described by client.programs.creating(Int.adapter, String.adapter) { value ->
            val tape by Tape(value)
            val disk by Disk(value)
            val reel by Reel(value)

            disk.Limit = Literal(5)
            disk.Seek(Literal(2))

            val moved by disk.Skip(Literal(4), Literal(true))

            Return(
                tape.Read().ToString() + Literal(" ") +
                        disk.Describe() + Literal(" ") +
                        moved.ToString() + disk.Position.ToString() + Literal(" ") +
                        reel.Read().ToString() + reel.Peek().ToString()
            )
        }

        assertEquals("40 seekable 4 11 4-4", described(4))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun inheritance(block: suspend (RemexClient<InheritanceClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(
                InheritanceServerEnvironment { InheritanceServerService() },
                transport
            )

            val client = RemexClient(InheritanceClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
