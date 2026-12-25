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
package remex.tests.property

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.dsl.reference.AsHandle
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.property.dsl.Count
import remex.tests.property.dsl.Counter
import remex.tests.property.dsl.Label
import remex.tests.property.dsl.Limit
import remex.tests.property.dsl.Pick
import remex.tests.property.dsl.Read
import remex.tests.property.dsl.Readable
import remex.tests.property.dsl.Reading
import remex.tests.property.dsl.Rewind
import remex.tests.property.dsl.Tape
import remex.tests.property.dsl.Total
import remex.tests.property.dsl.Twice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PropertyTest {

    // A direct call sets a var like Kotlin's setter.
    @Test
    fun direct() = properties { client ->
        client.setLimit(5)
        assertEquals(5, client.limit())
    }

    // A namespace object only names its functions, the client is the context.
    @Test
    fun namespace() = properties { client ->
        context(client) {
            Settings.setLabel("direct")
            assertEquals("direct", Settings.label())
        }
    }

    // Programs read and assign a var like a Kotlin property, with a receiver or without.
    @Test
    fun programs() = properties { client ->
        val updated by client.programs.creating(String.adapter, String.adapter) { text ->
            Settings.Label = text
            Limit = Literal(9L)

            val counter by Counter()
            counter.Count += Literal(2)

            Return(Settings.Label + Limit.ToString() + counter.Count.ToString() + counter.Read())
        }

        assertEquals("set92100", updated("set"))
    }

    // A resource is a handle of the marker it extends: programs call the members of that marker
    // on it, and pass it where that marker is expected.
    @Test
    fun resourceInheritance() = properties { client ->
        val read by client.programs.creating(Int.adapter, Int.adapter) { value ->
            val tape by Tape(value)

            tape.Rewind()
            Return(tape.Read() + Twice(tape.AsHandle()))
        }

        assertEquals(7 + 14, read(7))
    }

    // A lambda gives resources, a new one or one the program holds, which stay the program's.
    @Test
    fun resourceResults() = properties { client ->
        val summed by client.programs.creating(Int.adapter, Int.adapter) { count ->
            val held by Tape(Literal(10))

            val total by Total(count) { value ->
                val tape by If(value GreaterThan Literal(0)) { Optional(Tape(value)) }.Else { Null }
                tape
            }

            Return(total + Pick { held })
        }

        assertEquals(1 + 2 + 10, summed(3))
    }

    // A resource returned again is the one the client holds: closing either closes it.
    @Test
    fun resourceReturnedTwice() = properties { client ->
        val tape = client.tape(3)
        val again = client.same(tape)

        assertEquals(tape, again)

        again.close()

        assertFailsWith<IllegalStateException> { client.rewind(tape) }
    }

    // Handles compare like Kotlin's ==, by their objects, a resource passed as a handle too.
    @Test
    fun handleEquality() = properties { client ->
        val compared by client.programs.creating(Int.adapter, String.adapter) { value ->
            val tape by Tape(value)

            val equal by Reading(value) Equals Reading(value)
            val different by Reading(value) Equals Reading(value + Literal(1))
            val resource by Readable(tape) Equals tape.AsHandle()

            Return(equal.ToString() + different.ToString() + resource.ToString())
        }

        assertEquals("truefalsetrue", compared(3))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun properties(block: suspend (RemexClient<PropertyClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(
                PropertyServerEnvironment { PropertyServerService() },
                transport
            )

            val client = RemexClient(PropertyClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
