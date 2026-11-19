package shuttle.tests.property

import kotlinx.coroutines.test.runTest
import shuttle.client.ShuttleClient
import shuttle.client.adapter.adapter
import shuttle.client.dsl.reference.AsHandle
import shuttle.server.ShuttleServer
import shuttle.tests.property.dsl.Count
import shuttle.tests.property.dsl.Counter
import shuttle.tests.property.dsl.Label
import shuttle.tests.property.dsl.Limit
import shuttle.tests.property.dsl.Read
import shuttle.tests.property.dsl.Readable
import shuttle.tests.property.dsl.Reading
import shuttle.tests.property.dsl.Rewind
import shuttle.tests.property.dsl.SetLimit
import shuttle.tests.property.dsl.Tape
import shuttle.tests.property.dsl.Twice
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import shuttle.client.stdlib.dsl.Count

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
        with(client) {
            Settings.setLabel("direct")
            assertEquals("direct", Settings.label())
        }
    }

    // Programs assign a var with a receiver, and set one without through its function.
    @Test
    fun programs() = properties { client ->
        val updated by client.programs.creating(String.adapter, String.adapter) { text ->
            Settings.Label = text
            SetLimit(Literal(9L))

            val counter by Counter()
            counter.Count = counter.Count + Literal(2)

            Return(Settings.Label + Limit().ToString() + counter.Count.ToString() + counter.Read())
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

    private fun properties(block: suspend (ShuttleClient<PropertyClientEnvironment>) -> Unit) =
        runTest {
            val transport = MemoryTransport()
            val environment = PropertyServerEnvironment(PropertyServerService())
            val server = ShuttleServer(environment, transport)
            val client = ShuttleClient(PropertyClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
