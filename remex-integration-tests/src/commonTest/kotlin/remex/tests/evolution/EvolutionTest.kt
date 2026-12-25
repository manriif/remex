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
package remex.tests.evolution

import kotlinx.coroutines.test.runTest
import remex.client.ClientEnvironmentFactory
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.TestTransport
import remex.tests.evolution.v1.EvolutionClientEnvironmentV1
import remex.tests.evolution.v1.EvolutionServerEnvironmentV1
import remex.tests.evolution.v1.EvolutionServerServiceV1
import remex.tests.evolution.v1.area
import remex.tests.evolution.v1.dsl.LevelOf
import remex.tests.evolution.v1.dsl.ShapeOf
import remex.tests.evolution.v1.dsl.SignalOf
import remex.tests.evolution.v1.dsl.When
import remex.tests.evolution.v1.levelName
import remex.tests.evolution.v1.levelOf
import remex.tests.evolution.v1.refuse
import remex.tests.evolution.v1.shapeOf
import remex.tests.evolution.v1.signalName
import remex.tests.evolution.v1.signalOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import remex.tests.evolution.v1.Level as LevelV1
import remex.tests.evolution.v1.LevelRefusedException as LevelRefusedExceptionV1
import remex.tests.evolution.v1.Shape as ShapeV1
import remex.tests.evolution.v1.Signal as SignalV1

// Like Kotlin binary compatibility, a server adds cases to its enums and sealed hierarchies without
// breaking older clients. A case crosses by name, and one that the other side lacks fails the call
// that carries it.
class EvolutionTest {

    // An older client knows fewer entries, in another order. Those it knows cross by name.
    @Test
    fun reorderedEntries() = evolution(EvolutionClientEnvironmentV1()) { client ->
        assertEquals(LevelV1.High, client.levelOf("High"))
        assertEquals(LevelV1.Low, client.levelOf("Low"))
        assertEquals("High", client.levelName(LevelV1.High))
    }

    // An entry that the client lacks fails the call that returns it, like a when that meets it.
    @Test
    fun addedEntry() = evolution(EvolutionClientEnvironmentV1()) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.levelOf("Critical")
        }

        assertEquals("Level.Critical is not known to the client", failure.message)
    }

    // The cases of a sealed model cross by name too, with their fields.
    @Test
    fun addedCase() = evolution(EvolutionClientEnvironmentV1()) { client ->
        assertEquals(2.0, (client.shapeOf("square") as ShapeV1.Square).side)
        assertEquals(4.0, client.area(ShapeV1.Square(2.0)))

        val failure = assertFailsWith<IllegalStateException> {
            client.shapeOf("hexagon")
        }

        assertEquals("Shape.Hexagon is not known to the client", failure.message)
    }

    // So do the objects of a sealed hierarchy of objects.
    @Test
    fun addedObject() = evolution(EvolutionClientEnvironmentV1()) { client ->
        assertEquals(SignalV1.Pause, client.signalOf("Pause"))
        assertEquals("Hangup", client.signalName(SignalV1.Hangup))

        val failure = assertFailsWith<IllegalStateException> {
            client.signalOf("Kill")
        }

        assertEquals("Signal.Kill is not known to the client", failure.message)
    }

    // A server that lacks a case fails the call that sends it.
    @Test
    fun removedCase() = evolution(
        factory = EvolutionClientEnvironment(),
        environment = EvolutionServerEnvironmentV1 { EvolutionServerServiceV1() }
    ) { client ->
        assertEquals(4.0, client.area(Shape.Square(2.0)))

        val failure = assertFailsWith<IllegalArgumentException> {
            client.area(Shape.Hexagon(1.0))
        }

        assertEquals("A value of Shape has a case that the server does not know", failure.message)
    }

    // A fault that holds an entry the client lacks reaches it as its nearest ancestor without that
    // entry, like a fault the client does not know.
    @Test
    fun faultHoldingAddedEntry() = evolution(EvolutionClientEnvironmentV1()) { client ->
        val known = assertFailsWith<LevelRefusedExceptionV1> {
            client.refuse("High")
        }

        assertEquals(LevelV1.High, known.level)

        val ancestor = assertFailsWith<IllegalStateException> {
            client.refuse("Critical")
        }

        assertEquals(IllegalStateException::class, ancestor::class)
        assertEquals("refused", ancestor.message)
    }

    // The call of a program that returns a case the client lacks fails like a direct one. So a
    // when that covers every case the client knows always finds its branch.
    @Test
    fun addedCaseInProgram() = evolution(EvolutionClientEnvironmentV1()) { client ->
        val levels by client.programs.creating(String.adapter, String.adapter) { name ->
            val label by When(LevelOf(name)) {
                Is(LevelV1.High) { Literal("high") }
                Is(LevelV1.Low) { Literal("low") }
            }

            Return(label)
        }

        val shapes by client.programs.creating(String.adapter, String.adapter) { name ->
            val label by When(ShapeOf(name)) {
                Is(ShapeV1.Circle) { _ -> Literal("circle") }
                Is(ShapeV1.Square) { _ -> Literal("square") }
            }

            Return(label)
        }

        val signals by client.programs.creating(String.adapter, String.adapter) { name ->
            var label by "none"

            When(SignalOf(name)) {
                Is(SignalV1.Hangup) { label = Literal("hangup") }
                Is(SignalV1.Pause) { label = Literal("pause") }
            }

            Return(label)
        }

        assertEquals("high", levels("High"))
        assertEquals("square", shapes("square"))
        assertEquals("pause", signals("Pause"))

        val entry = assertFailsWith<IllegalStateException> { levels("Critical") }
        val case = assertFailsWith<IllegalStateException> { shapes("hexagon") }
        val signal = assertFailsWith<IllegalStateException> { signals("Kill") }

        assertEquals("Level.Critical is not known to the client", entry.message)
        assertEquals("Shape.Hexagon is not known to the client", case.message)
        assertEquals("Signal.Kill is not known to the client", signal.message)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun <Services> evolution(
        factory: ClientEnvironmentFactory<Services>,
        environment: ServerEnvironmentDefinition<Unit> =
            EvolutionServerEnvironment { EvolutionServerService() },
        block: suspend (RemexClient<Services>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(environment, transport)
        val client = RemexClient(factory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
